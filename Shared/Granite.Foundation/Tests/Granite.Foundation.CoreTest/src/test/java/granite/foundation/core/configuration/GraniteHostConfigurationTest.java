//////////////////////////////////////////////////////////////////////////////
// GraniteHostConfigurationTest.java
//////////////////////////////////////////////////////////////////////////////

package granite.foundation.core.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.modelmapper.Module;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("CommitStage")
public
class GraniteHostConfigurationTest
{
    private static KeyPair keys;
    private static RSAKey  jwk;

    private GraniteHostConfiguration configuration;
    private MockEnvironment          environment;

    @BeforeAll
    public static void
    generateKeys()
        throws Exception
    {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);
        keys = generator.generateKeyPair();
        jwk  =
            new RSAKey.Builder((RSAPublicKey)keys.getPublic())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .keyIDFromThumbprint()
                .build();
    }

    @BeforeEach
    public void
    setUp()
    {
        configuration = new GraniteHostConfiguration() {};
        environment   = new MockEnvironment();
    }

    @Test
    public void
    mapperRegistersEveryContributedModule()
    {
        List<String> registered = new ArrayList<>();
        ModelMapper  mapper     =
            configuration.createMapper(
                List.of(
                    (Module)modelMapper -> registered.add("first"),
                    (Module)modelMapper -> registered.add("second")));

        assertTrue(registered.containsAll(List.of("first","second")),registered.toString());
        assertEquals(2,registered.size());
        assertTrue(mapper != null);
    }

    @Test
    public void
    tokenlessPathsStartFromOverridableDefaults()
    {
        GraniteHostConfiguration extended =
            new GraniteHostConfiguration()
            {
                @Override
                protected List<String>
                getTokenlessPathPatterns(org.springframework.core.env.Environment environment)
                {
                    List<String> paths = new ArrayList<>(super.getTokenlessPathPatterns(environment));

                    paths.add("/extra");
                    return paths;
                }
            };

        assertTrue(extended.collectTokenlessPathPatterns(List.of(),environment).contains("/extra"));
    }

    @Test
    public void
    tokenlessPathsAreDefaultsPlusContributionsWithoutDuplicates()
    {
        environment.setProperty("strata.health.base-path","/session-command-service/health");

        List<String> defaults = configuration.collectTokenlessPathPatterns(List.of(),environment);
        List<String> combined =
            configuration.collectTokenlessPathPatterns(
                List.of(
                    GraniteTokenlessPaths.of("/session-command-service/login","/.well-known/jwks.json"),
                    GraniteTokenlessPaths.of("/session-command-service/login")),
                environment);

        assertTrue(combined.containsAll(defaults),combined.toString());
        assertTrue(combined.contains("/session-command-service/login"));
        assertTrue(combined.contains("/.well-known/jwks.json"));
        assertEquals(defaults.size() + 2,combined.size());
    }

    @Test
    public void
    jwtDecoderVerifiesAgainstLocalJwkSetWhenNoJwkSetUri()
        throws Exception
    {
        StaticListableBeanFactory factory = new StaticListableBeanFactory();
        JwtDecoder                decoder =
            configuration.createJwtDecoder(
                environment,
                List.of((ILocalJwkSetSource)() -> new JWKSet(jwk).toJSONObject()),
                factory.getBeanProvider(SslBundles.class));
        Jwt jwt = decoder.decode(sign("granite-session","granite-services"));

        assertEquals("1001",jwt.getSubject());
    }

    @Test
    public void
    jwtDecoderRequiresJwkSetUriWithoutLocalJwkSet()
    {
        StaticListableBeanFactory factory = new StaticListableBeanFactory();

        assertThrows(
            IllegalStateException.class,
            () ->
                configuration.createJwtDecoder(
                    environment,
                    List.of(),
                    factory.getBeanProvider(SslBundles.class)));
    }

    private static String
    sign(String issuer,String audience)
        throws Exception
    {
        Instant   now    = Instant.now();
        SignedJWT signed =
            new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(jwk.getKeyID()).build(),
                new JWTClaimsSet.Builder()
                    .subject("1001")
                    .issuer(issuer)
                    .audience(audience)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(now.plus(Duration.ofMinutes(5))))
                    .build());

        signed.sign(new RSASSASigner((RSAPrivateKey)keys.getPrivate()));
        return signed.serialize();
    }
}

//////////////////////////////////////////////////////////////////////////////
