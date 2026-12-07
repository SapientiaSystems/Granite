//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptor
//////////////////////////////////////////////////////////////////////////////

import { createContext, useCallback, useContext, useMemo, useReducer, useRef, useState } from "react";
import type { ReactElement, ReactNode }                  from "react";
import { PodLogWindow }                                  from "./PodLogWindow";
import { EMPTY_POD_LOG_WINDOWS, podLogWindowsReducer }   from "./PodLog";
import type { IPodLogSettings, IPodLogWindowState }      from "./PodLog";

export interface IPodLogContext
{
    readonly windows:       Array<IPodLogWindowState>;
    readonly open:          (pod: string, owner: string) => void;
    readonly focus:         (pod: string) => void;
    readonly close:         (pod: string) => void;
    readonly closeAttached: () => void;
    readonly configure:     (service: string, settings: IPodLogSettings,
                             onSettingsChange?: (change: Partial<IPodLogSettings>) => void) => void;
}

export interface IPodLogProviderProps
{
    readonly children?: ReactNode;
}

interface IPodLogConfig
{
    readonly service:  string;
    readonly settings: IPodLogSettings;
}

const PodLogContext = createContext<IPodLogContext | null>(null);

export function usePodLogs(): IPodLogContext | null
{
    return useContext(PodLogContext);
}

function sameConfig(a: IPodLogConfig | null, b: IPodLogConfig): boolean
{
    if (a == null || a.service !== b.service)
    {
        return false;
    }

    return (Object.keys(b.settings) as Array<keyof IPodLogSettings>).every(key => a.settings[key] === b.settings[key]);
}

export function PodLogProvider(props: IPodLogProviderProps): ReactElement
{
    const [state, dispatch] = useReducer(podLogWindowsReducer,EMPTY_POD_LOG_WINDOWS);
    const [config, setConfig] = useState<IPodLogConfig | null>(null);
    const settingsHandler     = useRef<((change: Partial<IPodLogSettings>) => void) | undefined>(undefined);

    const configure = useCallback((service: string, settings: IPodLogSettings,
                                   onSettingsChange?: (change: Partial<IPodLogSettings>) => void): void =>
    {
        const next: IPodLogConfig = { service: service, settings: settings };

        settingsHandler.current = onSettingsChange;
        setConfig(previous => sameConfig(previous,next) ? previous : next);
    }, []);

    const open          = useCallback((pod: string, owner: string): void => dispatch({ type: "open", pod: pod, owner: owner }), []);
    const focus         = useCallback((pod: string): void => dispatch({ type: "focus", pod: pod }), []);
    const close         = useCallback((pod: string): void => dispatch({ type: "close", pod: pod }), []);
    const closeAttached = useCallback((): void => dispatch({ type: "closeAttached" }), []);

    const value: IPodLogContext = useMemo(() => ({
        windows:       state.windows,
        open:          open,
        focus:         focus,
        close:         close,
        closeAttached: closeAttached,
        configure:     configure,
    }), [state.windows,open,focus,close,closeAttached,configure]);

    return (
        <PodLogContext.Provider value={value}>
            {props.children}
            {config != null && state.windows.map(w => (
                <PodLogWindow key={w.pod} service={config.service} pod={w.pod} owner={w.owner} settings={config.settings}
                              onSettingsChange={change => settingsHandler.current?.(change)}
                              zIndex={w.z} offset={w.offset}
                              onFocus={() => dispatch({ type: "focus", pod: w.pod })}
                              onClose={() => dispatch({ type: "close", pod: w.pod })}
                              onDetachedChange={detached => dispatch({ type: "detached", pod: w.pod, detached: detached })} />
            ))}
        </PodLogContext.Provider>
    );
}

//////////////////////////////////////////////////////////////////////////////
