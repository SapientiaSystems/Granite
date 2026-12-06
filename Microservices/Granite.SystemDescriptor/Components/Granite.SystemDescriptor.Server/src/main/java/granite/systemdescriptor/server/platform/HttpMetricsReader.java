//////////////////////////////////////////////////////////////////////////////
// HttpMetricsReader.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.platform;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public
class HttpMetricsReader
    implements IMetricsReader
{
    private final HttpClient client;
    private final Duration   timeout;

    public
    HttpMetricsReader(Duration t)
    {
        timeout = t;
        client  = HttpClient.newBuilder().connectTimeout(t).build();
    }

    @Override
    public CompletableFuture<Optional<List<MetricSample>>>
    read(String host,int port)
    {
        if (host == null || host.isBlank())
            return CompletableFuture.completedFuture(Optional.empty());

        HttpRequest request =
            HttpRequest
                .newBuilder(URI.create("http://" + host + ":" + port + "/metrics"))
                .timeout(timeout)
                .GET()
                .build();

        return
            client
                .sendAsync(request,HttpResponse.BodyHandlers.ofString())
                .thenApply(
                    response ->
                        response.statusCode() == 200
                            ? Optional.of(MetricSample.parse(response.body()))
                            : Optional.<List<MetricSample>>empty())
                .exceptionally(e -> Optional.empty());
    }
}

//////////////////////////////////////////////////////////////////////////////
