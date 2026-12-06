import {ISystemDescriptorCommandServiceClient} from "./ISystemDescriptorCommandServiceClient";
import {ICompletionStage} from "strata.foundation.core/Concurrent";
import {AbstractRestClient} from "strata.client.core/Service";
import {Guid} from "guid-typescript";
import {AbstractServiceRequest} from "strata.foundation.core/Transfer";
import {Instant} from "@js-joda/core";
import {
    DiscoverSystemDescriptorReply,
    DiscoverSystemDescriptorRequest
} from "granite.systemdescriptor.service/RequestReply";

export
class SystemDescriptorCommandServiceClient
    extends AbstractRestClient
    implements ISystemDescriptorCommandServiceClient
{
    constructor(baseUrl: string)
    {
        super(baseUrl);
        this.setHeader("Content-Type","application/json");
        this.setHeader("Access-Control-Allow-Origin","*");
    }

    setAuthorization(accessToken: string): ISystemDescriptorCommandServiceClient
    {
        if (super.hasHeader("Authorization"))
            super.clearHeader("Authorization");

        super.setHeader("Authorization","Bearer " + accessToken);
        return this;
    }

    close(): void
    {
        super.clearHeaders();
    }

    discoverSystemDescriptor(request: DiscoverSystemDescriptorRequest): ICompletionStage<DiscoverSystemDescriptorReply>
    {
        return this.doPost<DiscoverSystemDescriptorReply,DiscoverSystemDescriptorRequest>(
            "discover-system-descriptor",
            this.initializeRequest(request));
    }

    private initializeRequest<R extends AbstractServiceRequest>(request: R): R
    {
        if (request.requestId == null)
            request.requestId = Guid.create().toString();

        if (request.timestamp == null)
            request.timestamp = Instant.now().toString();

        return request;
    }
}
