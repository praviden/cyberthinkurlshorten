package com.example.shortener.service;

import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

@Component
public class UrlSafetyValidator {
    public String validate(String value) {
        if (value == null || value.isBlank() || value.length() > 2048) {
            throw new IllegalArgumentException("URL must contain between 1 and 2048 characters");
        }

        try {
            URI uri = new URI(value.trim()).normalize();
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
                throw new IllegalArgumentException("Only http and https URLs are supported");
            }
            if (host == null || host.isBlank() || uri.getRawUserInfo() != null) {
                throw new IllegalArgumentException("URL must have a host and must not contain credentials");
            }

            rejectLocalHost(host);
            return uri.toASCIIString();
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("URL is not a valid URI", exception);
        }
    }

    private void rejectLocalHost(String host) {
        String normalized = host.toLowerCase(Locale.ROOT);
        while (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.equals("localhost") || normalized.endsWith(".localhost") || normalized.endsWith(".local")) {
            throw new IllegalArgumentException("Local destinations are not supported");
        }

        if (normalized.indexOf(':') >= 0 || normalized.matches("[0-9.]+")) {
            try {
                InetAddress address = InetAddress.getByName(normalized);
                byte[] bytes = address.getAddress();
                boolean ipv6UniqueLocal = bytes.length == 16 && (bytes[0] & 0xFE) == 0xFC;
                if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress() || address.isMulticastAddress() || ipv6UniqueLocal) {
                    throw new IllegalArgumentException("Local destinations are not supported");
                }
            } catch (java.net.UnknownHostException exception) {
                throw new IllegalArgumentException("URL host is not a valid IP address", exception);
            }
        }
    }
}
