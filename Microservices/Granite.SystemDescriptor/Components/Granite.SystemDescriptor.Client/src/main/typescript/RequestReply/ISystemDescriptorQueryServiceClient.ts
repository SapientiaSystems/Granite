import {ISystemDescriptorQueryService} from "granite.systemdescriptor.service/RequestReply";

export
interface ISystemDescriptorQueryServiceClient
    extends ISystemDescriptorQueryService
{
    setAuthorization(accessToken: string): ISystemDescriptorQueryServiceClient;

    close(): void;
}
