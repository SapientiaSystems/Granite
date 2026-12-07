//////////////////////////////////////////////////////////////////////////////
// Granite.FrontEndController.Service
//////////////////////////////////////////////////////////////////////////////

export
type PreferenceType = "STRING" | "BOOLEAN" | "NUMBER" | "ENUM";

export
interface PreferenceDefinitionData
{
    key:            string;
    type:           PreferenceType;
    defaultValue:   unknown;
    allowedValues:  Array<unknown>;
    minimum?:       number | null;
    maximum?:       number | null;
}

//////////////////////////////////////////////////////////////////////////////
