//////////////////////////////////////////////////////////////////////////////
// SystemDescriptorQueryServiceClient.java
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
class SystemDescriptorQueryServiceClient
    extends RestEasyRestClient
    implements ISystemDescriptorQueryServiceClient
{
    public
    SystemDescriptorQueryServiceClient(ClientBuilder builder,String baseUrl)
    {
        super(
            builder,
            preprocessBaseUrl(baseUrl),
            "systemdescriptor-query-service/");
    }

    public
    SystemDescriptorQueryServiceClient(CountedClient client,String baseUrl)
    {
        super(
            client,
            preprocessBaseUrl(baseUrl),
            "systemdescriptor-query-service/");
    }

    public
    SystemDescriptorQueryServiceClient(CountedClient client,ExecutorService executor,String baseUrl)
    {
        super(
            client,
            executor,
            false,
            preprocessBaseUrl(baseUrl),
            "systemdescriptor-query-service/",
            new StandardResponseProcessor(),
            new BasicRetryExecutor());
    }

    @Override
    public CompletionStage<GetSystemDescriptorReply>
    getSystemDescriptor(GetSystemDescriptorRequest request)
    {
        return
            doPostAsync(
                "get-system-descriptor",
                GetSystemDescriptorReply.class,
                request);
    }

    @Override
    public CompletionStage<CheckSystemStatusReply>
    checkSystemStatus(CheckSystemStatusRequest request)
    {
        return
            doPostAsync(
                "check-system-status",
                CheckSystemStatusReply.class,
                request);
    }

    @Override
    public CompletionStage<GetPodLogReply>
    getPodLog(GetPodLogRequest request)
    {
        return
            doPostAsync(
                "get-pod-log",
                GetPodLogReply.class,
                request);
    }

    public SystemDescriptorQueryServiceClient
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
