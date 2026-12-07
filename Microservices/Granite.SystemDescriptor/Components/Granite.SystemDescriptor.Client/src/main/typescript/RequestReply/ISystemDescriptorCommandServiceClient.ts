import {ISystemDescriptorCommandService} from "granite.systemdescriptor.service/RequestReply";

export
interface ISystemDescriptorCommandServiceClient
    extends ISystemDescriptorCommandService
{
    setAuthorization(accessToken: string): ISystemDescriptorCommandServiceClient;

    close(): void;
}
