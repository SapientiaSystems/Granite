//////////////////////////////////////////////////////////////////////////////
// Granite.Web.SystemDescriptor
//////////////////////////////////////////////////////////////////////////////

import { useEffect, useMemo, useRef, useState }   from "react";
import type { MouseEvent, ReactElement }          from "react";
import { Badge, Group, Text }                     from "@mantine/core";
import { AgGridReact }                            from "ag-grid-react";
import type { CustomCellRendererProps }           from "ag-grid-react";
import { AllCommunityModule, ModuleRegistry,
         themeQuartz }                            from "ag-grid-community";
import type { ColDef, RowClassParams,
              SelectionChangedEvent }             from "ag-grid-community";
import { defaultExpanded, isPodRow, stateColor, stateLabel,
         toggle, visibleRows }                    from "./SystemRows";
import type { ISystemRow }                        from "./SystemRows";

ModuleRegistry.registerModules([AllCommunityModule]);

const gridTheme = themeQuartz.withParams({ columnBorder: true, headerBackgroundColor: "#e8e8e8" });

const gridStyles: string = ".system-group-row { font-weight: 700; background: var(--mantine-color-default-hover); }"
                         + " .system-child-row { color: var(--mantine-color-dimmed); }";

export interface ISystemGridProps
{
    readonly rows:                  Array<ISystemRow>;
    readonly loading?:              boolean;
    readonly onSelectedRowChange?:  (row: ISystemRow | null) => void;
    readonly onRowContextMenu?:     (row: ISystemRow, x: number, y: number) => void;
}

interface IGridContext
{
    expanded: ReadonlySet<string>;
    onToggle: (rowKey: string) => void;
}

function ElementCellRenderer(props: CustomCellRendererProps<ISystemRow,unknown,IGridContext>): ReactElement | null
{
    const row: ISystemRow | undefined = props.data;

    if (row == null)
    {
        return null;
    }

    const open: boolean = props.context.expanded.has(row.rowKey);

    function handleClick(event: MouseEvent): void
    {
        event.stopPropagation();
        props.context.onToggle(row!.rowKey);
    }

    return (
        <span style={{ display: "flex", alignItems: "center", gap: 6, paddingLeft: row.level * 20, height: "100%" }}>
            {row.hasChildren
                ? <span onClick={handleClick} aria-label={open ? "Collapse" : "Expand"}
                        style={{ cursor: "pointer", userSelect: "none", width: 14, fontSize: "0.75rem" }}>{open ? "▼" : "▶"}</span>
                : <span style={{ width: 14 }} />}
            <span style={{ overflow: "hidden", textOverflow: "ellipsis" }}>{row.name}</span>
        </span>
    );
}

function StateCellRenderer(props: CustomCellRendererProps<ISystemRow>): ReactElement | null
{
    const row: ISystemRow | undefined = props.data;

    if (row == null || row.kind === "connections")
    {
        return null;
    }

    return (
        <Group gap={6} wrap="nowrap" style={{ height: "100%" }}>
            <span style={{ width: 10, height: 10, borderRadius: 5, background: stateColor(row.state), display: "inline-block", flexShrink: 0 }} />
            <Text size="sm">{stateLabel(row.state)}</Text>
        </Group>
    );
}

function TagsCellRenderer(props: CustomCellRendererProps<ISystemRow>): ReactElement | null
{
    const tags: Array<string> = props.data?.tags ?? [];

    return (
        <Group gap={4} wrap="nowrap" style={{ height: "100%", overflow: "hidden" }}>
            {tags.map(tag => <Badge key={tag} size="sm" variant="light" color="blue">{tag}</Badge>)}
        </Group>
    );
}

function count(value: number | null | undefined): string
{
    return value == null ? "" : String(value);
}

export function SystemGrid(props: ISystemGridProps): ReactElement
{
    const [expanded, setExpanded] = useState<Set<string> | null>(null);
    const grid                    = useRef<AgGridReact<ISystemRow> | null>(null);

    useEffect(() =>
    {
        if (expanded === null && props.rows.length > 0)
        {
            setExpanded(defaultExpanded(props.rows));
        }
    }, [props.rows]);

    const open:    ReadonlySet<string> = expanded ?? defaultExpanded(props.rows);
    const visible: Array<ISystemRow>   = useMemo(() => visibleRows(props.rows,open), [props.rows,open]);
    const context: IGridContext        = { expanded: open, onToggle: (key: string) => setExpanded(toggle(open,key)) };

    const columnDefs: Array<ColDef<ISystemRow>> =
    [
        { field: "name",      headerName: "Element", flex: 3, minWidth: 260, cellRenderer: ElementCellRenderer },
        { field: "kindLabel", headerName: "Kind",    width: 150 },
        { colId: "tags",      headerName: "Serves",  flex: 2, minWidth: 160, cellRenderer: TagsCellRenderer,
          valueGetter: (p) => (p.data?.tags ?? []).join(", ") },
        { field: "min",       headerName: "Min",     width: 80, valueFormatter: (p) => count(p.value) },
        { field: "max",       headerName: "Max",     width: 80, valueFormatter: (p) => count(p.value) },
        { field: "current",   headerName: "Current", width: 100, valueFormatter: (p) => count(p.value) },
        { field: "state",     headerName: "Status",  width: 130, cellRenderer: StateCellRenderer },
        { field: "summary",   headerName: "Summary", width: 200 },
        { field: "detail",    headerName: "Detail",  flex: 3, minWidth: 240, tooltipField: "detail" },
    ];

    function handleContextMenu(event: MouseEvent<HTMLDivElement>): void
    {
        if (props.onRowContextMenu == null)
        {
            return;
        }

        const rowId: string | null | undefined = (event.target as HTMLElement).closest("[row-id]")?.getAttribute("row-id");
        const row:   ISystemRow | undefined    = rowId == null ? undefined : visible.find(r => r.rowKey === rowId);

        if (!isPodRow(row))
        {
            return;
        }

        event.preventDefault();
        grid.current?.api?.getRowNode(row!.rowKey)?.setSelected(true,true);
        props.onRowContextMenu(row!,event.clientX,event.clientY);
    }

    return (
        <>
            <style>{gridStyles}</style>
            <div className="ag-theme-quartz" style={{ flex: 1, minHeight: 0, width: "100%" }} onContextMenu={handleContextMenu}>
                <AgGridReact<ISystemRow>
                    ref={grid}
                    theme={gridTheme}
                    loading={props.loading ?? false}
                    overlayLoadingTemplate="Checking the system..."
                    overlayNoRowsTemplate="No system description"
                    rowData={visible}
                    columnDefs={columnDefs}
                    defaultColDef={{ sortable: false, resizable: true }}
                    context={context}
                    getRowId={(params) => params.data.rowKey}
                    rowSelection={{ mode: "singleRow", checkboxes: false, enableClickSelection: true }}
                    onSelectionChanged={(event: SelectionChangedEvent<ISystemRow>) =>
                        props.onSelectedRowChange?.(event.api.getSelectedRows()[0] ?? null)}

                    rowClassRules={{
                        "system-group-row": (params: RowClassParams<ISystemRow>) => params.data?.kind === "group",
                        "system-child-row": (params: RowClassParams<ISystemRow>) => (params.data?.level ?? 0) === 2,
                    }}
                />
            </div>
        </>
    );
}

//////////////////////////////////////////////////////////////////////////////
