import {ISystemDescriptorQueryServiceClient} from "./ISystemDescriptorQueryServiceClient";
import {ICompletionStage} from "strata.foundation.core/Concurrent";
import {AbstractRestClient} from "strata.client.core/Service";
import {Guid} from "guid-typescript";
import {AbstractServiceRequest} from "strata.foundation.core/Transfer";
import {Instant} from "@js-joda/core";
import {
    CheckSystemStatusReply,
    CheckSystemStatusRequest,
    GetPodLogReply,
    GetPodLogRequest,
    GetSystemDescriptorReply,
    GetSystemDescriptorRequest
} from "granite.systemdescriptor.service/RequestReply";

export
class SystemDescriptorQueryServiceClient
    extends AbstractRestClient
    implements ISystemDescriptorQueryServiceClient
{
    constructor(baseUrl: string)
    {
        super(baseUrl);
        this.setHeader("Content-Type","application/json");
        this.setHeader("Access-Control-Allow-Origin","*");
    }

    setAuthorization(accessToken: string): ISystemDescriptorQueryServiceClient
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

    getSystemDescriptor(request: GetSystemDescriptorRequest): ICompletionStage<GetSystemDescriptorReply>
    {
        return this.doPost<GetSystemDescriptorReply,GetSystemDescriptorRequest>(
            "get-system-descriptor",
            this.initializeRequest(request));
    }

    checkSystemStatus(request: CheckSystemStatusRequest): ICompletionStage<CheckSystemStatusReply>
    {
        return this.doPost<CheckSystemStatusReply,CheckSystemStatusRequest>(
            "check-system-status",
            this.initializeRequest(request));
    }

    getPodLog(request: GetPodLogRequest): ICompletionStage<GetPodLogReply>
    {
        return this.doPost<GetPodLogReply,GetPodLogRequest>(
            "get-pod-log",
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
