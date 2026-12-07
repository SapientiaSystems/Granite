//////////////////////////////////////////////////////////////////////////////
// Granite.Web.Authentication
//////////////////////////////////////////////////////////////////////////////

import { useCallback }       from "react";
import { useAuthentication } from "./AuthenticationContext";

export function subViewOf<T extends string>(stored: string | undefined,sections: ReadonlyArray<T>,fallback: T): T
{
    return sections.find((section: T) => section === stored) ?? fallback;
}

export function useSubView<T extends string>(view: string,sections: ReadonlyArray<T>,fallback: T): [T,(value: T) => void]
{
    const { state, selectSubView } = useAuthentication();
    const selected: T              = subViewOf(state.subViews[view],sections,fallback);
    const select                   = useCallback((value: T) => { void selectSubView(view,value); },[selectSubView,view]);

    return [selected,select];
}

//////////////////////////////////////////////////////////////////////////////
