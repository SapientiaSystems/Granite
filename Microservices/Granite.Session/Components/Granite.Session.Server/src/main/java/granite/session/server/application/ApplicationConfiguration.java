//////////////////////////////////////////////////////////////////////////////
// ApplicationConfiguration.java
//////////////////////////////////////////////////////////////////////////////

package granite.session.server.application;

import granite.foundation.core.security.ApplicationRolesManager;
import granite.foundation.core.security.TwoFactorSettings;
import granite.session.server.domain.IOktaLoginTransactionRepository;
import granite.session.server.domain.IPendingLoginRepository;
import granite.session.server.domain.ISessionRepository;
import granite.session.service.event.ISessionEventSender;
import granite.user.client.requestreply.IUserCommandServiceClient;
import granite.user.client.requestreply.IUserQueryServiceClient;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import strata.foundation.spring.inject.RequestScoped;
import strata.server.core.notification.IEmailMessageSender;
import strata.server.core.notification.ITextMessageSender;

import java.time.Clock;
import java.time.Duration;

@Configuration
@EnableTransactionManagement
public
class ApplicationConfiguration
{
    @Bean
    @RequestScoped
    public ITransactionalSessionCommandService
    sessionCommandService(
        ISessionRepository              repository,
        IOktaLoginTransactionRepository transactionRepository,
        IJwtTokenService                jwtTokenService,
        IRefreshTokenService            refreshTokenService,
        IUserCommandServiceClient       userCommandServiceClient,
        IUserQueryServiceClient         userQueryServiceClient,
        IOktaClient                     oktaClient,
        OktaSettings                    oktaSettings,
        PasswordLoginSettings           passwordSettings,
        IApplicationLoginGate           loginGate,
        ISessionEventSender             sender,
        ModelMapper                     mapper,
        @Value("${granite.session.max-lifetime:PT24H}") String maxLifetime,
        @Value("${granite.session.token.renewal-margin:PT2M}") String renewalMargin,
        Clock                           clock,
        ApplicationRolesManager         roles,
        IServiceTokenIssuer             serviceTokenIssuer,
        IPendingLoginRepository         pendingLoginRepository,
        TwoFactorSettings               twoFactorSettings,
        TwoFactorLoginSettings          twoFactorLoginSettings,
        IEmailMessageSender             loginCodeEmailSender,
        ITextMessageSender              loginCodeTextSender)
    {
        return
            new SessionCommandService(
                repository,
                transactionRepository,
                jwtTokenService,
                refreshTokenService,
                userCommandServiceClient,
                userQueryServiceClient,
                oktaClient,
                oktaSettings,
                passwordSettings,
                loginGate,
                sender,
                mapper,
                Duration.parse(maxLifetime),
                Duration.parse(renewalMargin),
                clock,
                roles,
                serviceTokenIssuer,
                new TwoFactorLogin(
                    pendingLoginRepository,
                    twoFactorSettings,
                    twoFactorLoginSettings,
                    loginCodeEmailSender,
                    loginCodeTextSender));
    }

    @Bean
    @RequestScoped
    public ITransactionalSessionQueryService
    sessionQueryService(ISessionRepository repository,ModelMapper mapper)
    {
        return new SessionQueryService(repository,mapper);
    }
}

//////////////////////////////////////////////////////////////////////////////
