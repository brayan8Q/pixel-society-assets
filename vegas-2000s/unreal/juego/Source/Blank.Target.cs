using UnrealBuildTool;
public class BlankTarget : TargetRules
{
	public BlankTarget(TargetInfo Target) : base(Target) { Type = TargetType.Game; DefaultBuildSettings = BuildSettingsVersion.Latest; IncludeOrderVersion = EngineIncludeOrderVersion.Latest; ExtraModuleNames.Add("Vegas"); }
}
