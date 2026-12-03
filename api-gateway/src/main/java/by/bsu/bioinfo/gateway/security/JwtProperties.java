package by.bsu.bioinfo.gateway.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, List<String> publicPaths) {
}
