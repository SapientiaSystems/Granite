//////////////////////////////////////////////////////////////////////////////
// Granite.Web.Navigator
//////////////////////////////////////////////////////////////////////////////

import type { ReactElement }    from "react";
import { Group, Title, Stack }  from "@mantine/core";
import { PreferencesView }      from "granite.web.account/Preference";
import { SystemPreferencesSection } from "./SystemPreferencesSection";

export interface IUserViewProps
{
    readonly userName?: string;
    readonly userRole?: string;
}

export function AccountView(props: IUserViewProps): ReactElement
{
    return (
        <Stack gap={0} className="view-container">
            <Group gap="sm" className="view-toolbar" px="sm" py={6} />
            <Stack gap="md" p="md" style={{ flex: 1, minHeight: 0, overflowY: "auto" }}>
                <Title order={2}>User Preferences</Title>
                <PreferencesView
                    userName={props.userName ?? "Sample User"}
                    userRole={props.userRole ?? "User"}
                >
                    <SystemPreferencesSection />
                </PreferencesView>
            </Stack>
        </Stack>
    );
}

//////////////////////////////////////////////////////////////////////////////
