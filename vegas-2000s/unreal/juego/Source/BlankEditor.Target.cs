using UnrealBuildTool;
public class BlankEditorTarget : TargetRules
{
	public BlankEditorTarget(TargetInfo Target) : base(Target) { Type = TargetType.Editor; DefaultBuildSettings = BuildSettingsVersion.Latest; IncludeOrderVersion = EngineIncludeOrderVersion.Latest; ExtraModuleNames.Add("Vegas"); }
}
