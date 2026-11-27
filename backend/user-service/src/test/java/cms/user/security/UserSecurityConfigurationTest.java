package cms.user.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import jakarta.servlet.Filter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

class UserSecurityConfigurationTest {
    @TempDir
    Path directory;

    @Test
    void rejectsSuppliedInvalidOrExpiredTokensAndEnforcesAdminRole() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        var pem = Files.writeString(directory.resolve("public.pem"), "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(pair.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n");
        var key = new RSAKey.Builder((RSAPublicKey) pair.getPublic()).privateKey(pair.getPrivate()).build();
        var signer = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));

        try (var context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("jwt-fixture",
                    Map.of("CMS_JWT_PUBLIC_KEY_PATH", pem.toString())));
            context.register(Probe.class);
            context.refresh();
            var mvc = MockMvcBuilders.webAppContextSetup(context)
                    .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();

            mvc.perform(post("/api/v1/auth/login")).andExpect(status().isOk());
            mvc.perform(post("/api/v1/auth/login").header("Authorization", "Bearer invalid"))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("SYS_INVALID_TOKEN"));
            mvc.perform(post("/api/v1/auth/login").header("Authorization", token(signer, "CUSTOMER", -120)))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("SYS_TOKEN_EXPIRED"));
            mvc.perform(get("/api/v1/admin/users")).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("SYS_AUTHENTICATION_REQUIRED"));
            mvc.perform(get("/api/v1/admin/users").header("Authorization", token(signer, "CUSTOMER", 1800)))
                    .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("SYS_ACCESS_DENIED"));
            mvc.perform(get("/api/v1/admin/users").header("Authorization", token(signer, "ADMIN", 1800)))
                    .andExpect(status().isOk());
        }
    }

    private static String token(NimbusJwtEncoder signer, String role, long expiresIn) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().subject("42").issuer("cms-user-service").audience(List.of("cms-api"))
                .issuedAt(now.minusSeconds(180)).expiresAt(now.plusSeconds(expiresIn))
                .id("fixture").claim("role", role).build();
        return "Bearer " + signer.encode(
                JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims)).getTokenValue();
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @Import({UserSecurityConfiguration.class, JwtVerificationConfiguration.class,
            UserHttpProblems.class, ProbeController.class})
    static class Probe {
        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }
    }

    @RestController
    static class ProbeController {
        @PostMapping("/api/v1/auth/login")
        String login() {
            return "fixture";
        }

        @GetMapping("/api/v1/admin/users")
        String list() {
            return "fixture";
        }
    }
}
