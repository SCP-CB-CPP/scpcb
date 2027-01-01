Type ParsingStates
    Field State%
    Field Section$
    Field Key$
    Field Value$

    Field Path$
    Field ReverseMods%
    Field AppendEmptySection%
    Field NextMod.ActiveMods
    Field ReachedEnd%
    Field File%
End Type

Const PARSE_KEY_VALUE = 1
Const PARSE_SECTION = 2
Const PARSE_COMMENT = 3

Const PARSE_MODS_NONE = 0
Const PARSE_MODS_TRAVERSE = 1
Const PARSE_MODS_TRAVERSE_REVERSE = 2

Function ParseIniAdvanceFile%(state.ParsingStates)
    If state\ReachedEnd Then Return 0
    While state\NextMod <> Null And FileType(state\NextMod\Path + state\Path) <> 1
        If state\ReverseMods Then state\NextMod = Before state\NextMod Else state\NextMod = After state\NextMod
    Wend
    If state\NextMod <> Null Then
        Local path$ = state\NextMod\Path + state\Path
        Local f% = ReadFile(path)
        If (Not state\ReverseMods) And FileType(path + ".OVERRIDE") = 1 Then state\ReachedEnd = True
        If state\ReverseMods Then state\NextMod = Before state\NextMod Else state\NextMod = After state\NextMod
        Return f
    Else If Not state\ReverseMods Then
        state\ReachedEnd = True
        If FileType(state\Path) = 1 Then Return ReadFile(state\Path)
    EndIf
    Return 0
End Function

Function ParseIniBegin.ParsingStates(file$, appendEmptySection% = True, modMode% = PARSE_MODS_TRAVERSE, validatePath% = True)
    If validatePath And (Not ValidatePath(file)) Then RuntimeErrorExt("Ini path " + Chr(34) + file + Chr(34) + " points outside of game directory.")

    Local state.ParsingStates = New ParsingStates
    state\Path = file
    If modMode = PARSE_MODS_TRAVERSE_REVERSE Then state\ReverseMods = True
    state\AppendEmptySection = appendEmptySection
    If modMode <> PARSE_MODS_NONE Then
        If state\ReverseMods Then
            Local hasOverride%
            state\NextMod = Last ActiveMods
            For m.ActiveMods = Each ActiveMods
                Local modFile$ = m\Path + file
                If FileType(modFile) = 1 And FileType(modFile + ".OVERRIDE") = 1 Then
                    hasOverride = True
                    state\NextMod = m
                    Exit
                EndIf
            Next
            If hasOverride Lor FileType(file) <> 1 Then
                state\File = ParseIniAdvanceFile(state)
            Else
                state\File = ReadFile(file)
            End If
        Else
            state\NextMod = First ActiveMods
            state\File = ParseIniAdvanceFile(state)
        End If
    Else
        state\ReachedEnd = True
        state\File = ReadFile(file)
    EndIf
    Return state
End Function

Const ASCII_POUND = 35
Const ASCII_SEMICOLON = 59
Const ASCII_OPEN_BRACKET = 91

Function ParseIniMove%(state.ParsingStates)
    If state\File = 0 Then Return False
    If Eof(state\File) Then
        CloseFile(state\File)

        state\File = ParseIniAdvanceFile(state)
        If state\File = 0 Then
            If state\Section <> "" And state\AppendEmptySection Then
                state\Section = ""
                state\State = PARSE_SECTION
                Return True
            End If
            Return False
        End If
    End If
    
    Local l$ = Trim(ReadLine(state\File))
    Local ch% = Asc(l)
    
    If l = "" Lor ch = ASCII_POUND Lor ch = ASCII_SEMICOLON Then
        state\State = PARSE_COMMENT
        Return True
    End If
    
    If ch = ASCII_OPEN_BRACKET Then
        state\Section = Trim(Mid(l, 2, Len(l) - 2))
        If state\Section = "" Then RuntimeErrorExt("Empty section name in file " + state\Path + ".")
        state\State = PARSE_SECTION
        Return True
    End If

    Local splitterPos% = Instr(l, "=")
    If splitterPos = 0 Then
        state\State = PARSE_COMMENT
        Return True
    Else
        state\Key = Trim(Left(l, splitterPos - 1))
        state\Value = Trim(Right(l, Len(l) - splitterPos))
        state\State = PARSE_KEY_VALUE
        Return True
    End If
End Function

Function ParseIniEnd(state.ParsingStates)
    If state\File <> 0 Then CloseFile(state\File)
    Delete state
End Function
