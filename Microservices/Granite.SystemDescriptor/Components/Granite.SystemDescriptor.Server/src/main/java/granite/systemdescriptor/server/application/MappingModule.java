//////////////////////////////////////////////////////////////////////////////
// MappingModule.java
//////////////////////////////////////////////////////////////////////////////

package granite.systemdescriptor.server.application;

import granite.systemdescriptor.server.domain.DatabaseDescriptor;
import granite.systemdescriptor.server.domain.FrontEndDescriptor;
import granite.systemdescriptor.server.domain.ServiceDescriptor;
import granite.systemdescriptor.server.domain.SystemDescriptor;
import granite.systemdescriptor.service.requestreply.DatabaseDescriptorData;
import granite.systemdescriptor.service.requestreply.FrontEndDescriptorData;
import granite.systemdescriptor.service.requestreply.ServiceDescriptorData;
import granite.systemdescriptor.service.requestreply.SystemDescriptorData;
import org.modelmapper.Converter;
import org.modelmapper.ModelMapper;
import org.modelmapper.Module;

import java.util.stream.Collectors;

public
class MappingModule
    implements Module
{
    @Override
    public void
    setupModule(ModelMapper mapper)
    {
        Converter<SystemDescriptor,SystemDescriptorData> toData =
            context ->
            {
                SystemDescriptor source = context.getSource();

                return
                    source == null
                        ? null
                        : new SystemDescriptorData()
                            .setSystemDescriptorId(source.getPrimaryId())
                            .setSystemKey(source.getSystemKey())
                            .setEnvironment(source.getEnvironment())
                            .setDiscovered(source.getDiscovered())
                            .setKubernetes(source.isKubernetes())
                            .setVersion(source.getVersion())
                            .setFrontends(source.getFrontends().stream().map(this::toData).collect(Collectors.toList()))
                            .setServices(source.getServices().stream().map(this::toData).collect(Collectors.toList()))
                            .setDatabases(source.getDatabases().stream().map(this::toData).collect(Collectors.toList()));
            };

        mapper
            .emptyTypeMap(SystemDescriptor.class,SystemDescriptorData.class)
            .setConverter(toData);
    }

    private FrontEndDescriptorData
    toData(FrontEndDescriptor source)
    {
        return
            new FrontEndDescriptorData()
                .setName(source.getName())
                .setDisplayName(source.getDisplayName())
                .setDeployment(source.getDeployment())
                .setImage(source.getImage())
                .setMinReplicas(source.getMinReplicas())
                .setMaxReplicas(source.getMaxReplicas())
                .setSelector(source.getSelector())
                .setHealthPath(source.getHealthPath())
                .setPort(source.getPort())
                .setScheme(source.getScheme())
                .setApplication(source.getApplication())
                .setHosts(source.getHosts());
    }

    private ServiceDescriptorData
    toData(ServiceDescriptor source)
    {
        return
            new ServiceDescriptorData()
                .setName(source.getName())
                .setDisplayName(source.getDisplayName())
                .setDeployment(source.getDeployment())
                .setImage(source.getImage())
                .setMinReplicas(source.getMinReplicas())
                .setMaxReplicas(source.getMaxReplicas())
                .setSelector(source.getSelector())
                .setHealthPath(source.getHealthPath())
                .setPort(source.getPort())
                .setScheme(source.getScheme())
                .setRole(source.getRole())
                .setHostedServices(source.getHostedServices())
                .setGrouped(source.isGrouped());
    }

    private DatabaseDescriptorData
    toData(DatabaseDescriptor source)
    {
        return
            new DatabaseDescriptorData()
                .setName(source.getName())
                .setDisplayName(source.getDisplayName())
                .setType(source.getType())
                .setEndpoint(source.getEndpoint())
                .setDatabase(source.getDatabase())
                .setAccess(source.getAccess())
                .setInstances(source.getInstances())
                .setCluster(source.getCluster())
                .setMaxConnections(source.getMaxConnections());
    }
}

//////////////////////////////////////////////////////////////////////////////
