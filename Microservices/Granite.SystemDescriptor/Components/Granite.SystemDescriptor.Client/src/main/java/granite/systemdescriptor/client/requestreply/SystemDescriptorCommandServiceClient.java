//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorCommandServiceClient.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.client.requestreply;

import granite.systemdescriptor.service.requestreply.*;
import jakarta.ws.rs.client.ClientBuilder;
import strata.client.core.service.CountedClient;
import strata.client.core.service.StandardResponseProcessor;
import strata.client.resteasy.service.RestEasyRestClient;
import strata.foundation.core.utility.BasicRetryExecutor;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;

public
class SystemDescriptorCommandServiceClient
    extends RestEasyRestClient
    implements ISystemDescriptorCommandServiceClient
{
    public
    SystemDescriptorCommandServiceClient(ClientBuilder builder,String baseUrl)
    {
        super(
            builder,
            preprocessBaseUrl(baseUrl),
            "systemdescriptor-command-service/");
    }

    public
    SystemDescriptorCommandServiceClient(CountedClient client,String baseUrl)
    {
        super(
            client,
            preprocessBaseUrl(baseUrl),
            "systemdescriptor-command-service/");
    }

    public
    SystemDescriptorCommandServiceClient(CountedClient client,ExecutorService executor,String baseUrl)
    {
        super(
            client,
            executor,
            false,
            preprocessBaseUrl(baseUrl),
            "systemdescriptor-command-service/",
            new StandardResponseProcessor(),
            new BasicRetryExecutor());
    }

    @Override
    public CompletionStage<DiscoverSystemDescriptorReply>
    discoverSystemDescriptor(DiscoverSystemDescriptorRequest request)
    {
        return
            doPostAsync(
                "discover-system-descriptor",
                DiscoverSystemDescriptorReply.class,
                request);
    }

    public SystemDescriptorCommandServiceClient
    setAuthorizationHeader(String accessToken)
    {
        setHeader("Authorization","Bearer " + accessToken);
        return this;
    }

    private static String
    preprocessBaseUrl(String baseUrl)
    {
        return
            baseUrl.endsWith("/")
                ? baseUrl
                : baseUrl + '/';
    }
}

//////////////////////////////////////////////////////////////////////////////
