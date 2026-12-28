Type ParsingStates
    Field State%
    Field Section$
    Field Key$
    Field Value$

    Field File%
    Field ApppendEmptySection%
End Type

Const PARSE_KEY_VALUE = 1
Const PARSE_SECTION = 2
Const PARSE_COMMENT = 3

Function ParseIniBegin.ParsingStates(file$, appendEmptySection% = True)
    Local state.ParsingStates = New ParsingStates
    state\File = ReadFile(file)
    state\ApppendEmptySection = appendEmptySection
    Return state
End Function

Const ASCII_POUND = 35
Const ASCII_SEMICOLON = 59
Const ASCII_OPEN_BRACKET = 91

Function ParseIniMove%(state.ParsingStates)
    If Eof(state\File) Then
        If state\Section <> "" And state\ApppendEmptySection Then
            state\Section = ""
            state\State = PARSE_SECTION
            Return True
        End If
        Return False
    End If
    
    Local l$ = Trim(ReadLine(state\File))
    Local ch% = Asc(l)
    
    If l = "" Lor ch = ASCII_POUND Lor ch = ASCII_SEMICOLON Then
        state\State = PARSE_COMMENT
        Return True
    End If
    
    If ch = ASCII_OPEN_BRACKET Then
        state\Section = Trim(Mid(l, 2, Len(l) - 2))
        If state\Section = "" Then RuntimeErrorExt("Empty section name.")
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
    CloseFile(state\File)
    Delete state
End Function
