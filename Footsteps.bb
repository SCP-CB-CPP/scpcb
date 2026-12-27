Const FOOTSTEPS_DATA_PATH$ = "Data/footsteps.ini"

Type Footsteps
    Field Name$
    Field VolumeFactor#

    Field Walk%[10]
    Field WalkCount%
    Field Run%[10]
    Field RunCount%
End Type

Function FindFootsteps.Footsteps(name$)
    For f.Footsteps = Each Footsteps
        If f\Name = name Then
            Return f
        End If
    Next
    Return Null
End Function

Function InitFootstepsFromFile%(file$)
    If FileType(file) <> 1 Then Return False

    Local f.Footsteps = Null

	Local parse.ParsingStates = ParseIniBegin(file, False)
	While ParseIniMove(parse)
		Select parse\State
			Case PARSE_SECTION
                If f <> Null And f\WalkCount = 0 Then RuntimeErrorExt("Footsteps "+Chr(34)+f\Name+Chr(34)+" has no walk sounds.")
                f = FindFootsteps(parse\Section)
                If f <> Null Then
                    f = Null
                    Continue
                Else
                    f = New Footsteps
                    f\Name = parse\Section
                    f\VolumeFactor = 1.0
                EndIf

			Case PARSE_KEY_VALUE
                If f = Null Then Continue

				Select parse\Key
                    Case "volume factor"
                        f\VolumeFactor = Float(parse\Value)
					Case "walk"
                        If f\WalkCount <> 0 Then RuntimeErrorExt("Duplicate walk key in footsteps "+Chr(34)+f\Name+Chr(34)+".")
                        For f\WalkCount = 0 To 9
                            Local path$ = Format(parse\Value, f\WalkCount + 1)
                            If FileType(DetermineModdedSoundPath(path)) <> 1 Then Exit
                            f\Walk[f\WalkCount] = LoadSound_Strict(path)
                        Next
					Case "run"
                        If f\RunCount <> 0 Then RuntimeErrorExt("Duplicate run key in footsteps "+Chr(34)+f\Name+Chr(34)+".")
                        For f\RunCount = 0 To 9
                            path$ = Format(parse\Value, f\RunCount + 1)
                            If FileType(DetermineModdedSoundPath(path)) <> 1 Then Exit
                            f\Run[f\RunCount] = LoadSound_Strict(path)
                        Next
					Default
						RuntimeErrorExt("Unknown key "+Chr(34)+parse\Key+Chr(34)+" in footsteps "+Chr(34)+f\Name+Chr(34)+".")
				End Select
		End Select
	Wend
    If f <> Null And f\WalkCount = 0 Then RuntimeErrorExt("Footsteps "+Chr(34)+f\Name+Chr(34)+" has no walk sounds.")
	ParseIniEnd(parse)
    Return True
End Function

Global DefaultSteps.Footsteps
Global ForestSteps.Footsteps
Global PDSteps.Footsteps
Global SCP049Steps.Footsteps
Global MTFSteps.Footsteps
Global SCPSteps.Footsteps

Function InitFootsteps()
    For f.Footsteps = Each Footsteps
        For i% = 0 To f\WalkCount - 1
            FreeSound_Strict(f\Walk[i])
        Next
        For i% = 0 To f\RunCount - 1
            FreeSound_Strict(f\Run[i])
        Next
        Delete f
    Next

    Local hasOverride = False
    For m.ActiveMods = Each ActiveMods
		Local modFootsteps$ = m\Path + FOOTSTEPS_DATA_PATH
		If Not InitFootstepsFromFile(modFootsteps) Then Continue
        If FileType(modFootsteps + ".OVERRIDE") = 1 Then hasOverride = True : Exit
	Next
    If Not hasOverride Then InitFootstepsFromFile(FOOTSTEPS_DATA_PATH)

    DefaultSteps = FindFootsteps("default")
    If DefaultSteps = Null Then RuntimeErrorExt("Missing default footsteps.")
    ForestSteps = FindFootsteps("forest")
    PDSteps = FindFootsteps("pocket dimension")
    SCP049Steps = FindFootsteps("scp049")
    MTFSteps = FindFootsteps("mtf")
    SCPSteps = FindFootsteps("scp")
End Function

Global CurrStepSFX.Footsteps

Function PlayFootstep(sprint#, crouch#)
    If CurrStepSFX=Null Then CurrStepSFX = GetStepSound(Collider)

    Local volume#
    If sprint = 1.0 Then
        volume = 2.5-(crouch*0.6)
    Else
        volume = 4.0
    EndIf
    PlayerSoundVolume = Max(volume*CurrStepSFX\VolumeFactor, PlayerSoundVolume)

    Local tempchn%
    If sprint = 1.0 Lor CurrStepSFX\RunCount = 0 Then
        tempchn = PlaySound_Strict(CurrStepSFX\Walk[Rand(0, CurrStepSFX\WalkCount - 1)])
    Else
        tempchn = PlaySound_Strict(CurrStepSFX\Run[Rand(0, CurrStepSFX\RunCount - 1)])
    EndIf

    ChannelVolume tempchn, (1.0-(crouch*0.6))*SFXVolume#
End Function

Function GetStepSound.Footsteps(entity%)
    Local picker%,brush%,texture%,name$
    Local mat.Materials
    
    picker = LinePick(EntityX(entity),EntityY(entity),EntityZ(entity),0,-1,0)
    If picker <> 0 Then
        If GetEntityType(picker) <> HIT_MAP Then Return DefaultSteps
        brush = GetSurfaceBrush(GetSurface(picker,CountSurfaces(picker)))
        If brush <> 0 Then
            texture = GetBrushTexture(brush,3)
            If texture <> 0 Then
                name = StripPath(TextureName(texture))
                If (name <> "") Then FreeTexture(texture)
				For mat.Materials = Each Materials
					If mat\name = name Then
						If mat\StepSound <> Null Then
							FreeBrush(brush)
							Return mat\StepSound
						EndIf
						Exit
					EndIf
				Next                
			EndIf
			texture = GetBrushTexture(brush,2)
			If texture <> 0 Then
				name = StripPath(TextureName(texture))
				If (name <> "") Then FreeTexture(texture)
				For mat.Materials = Each Materials
					If mat\name = name Then
						If mat\StepSound <> Null Then
							FreeBrush(brush)
							Return mat\StepSound
						EndIf
						Exit
					EndIf
				Next                
			EndIf
			texture = GetBrushTexture(brush,1)
			If texture <> 0 Then
				name = StripPath(TextureName(texture))
				If (name <> "") Then FreeTexture(texture)
				FreeBrush(brush)
				For mat.Materials = Each Materials
					If mat\name = name Then
						If mat\StepSound <> Null Then
							Return mat\StepSound
						EndIf
						Exit
					EndIf
				Next                
			EndIf
		EndIf
	EndIf
    
    Return DefaultSteps
End Function
