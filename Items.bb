Global PlayerInventory.Inventories = New Inventories
PlayerInventory\Size = 10
Function Inventory.Items(n%)
	Return PlayerInventory\Items[n]
End Function
Function SetInventory(n%, it.Items)
	PlayerInventory\Items[n] = it
End Function
Global SelectedItem.Items

Global ClosestItem.Items

Global LastItemID%

Include "BodyRegions.bb"

Type ItemTemplates
	Field displayname$
	Field name$
	Field group$
	
	Field sound%, customSoundPath$
	
	Field found%
	
	Field obj%, objpath$
	Field invimg%,invimg2%,invimgpath$
	Field imgpath$, img%
	
	Field isAnim%
	
	Field scale#
	;Field bumptex%
	Field tex%, texpath$

	Field bodyregion.BodyRegions
End Type 

Function CreateItemTemplate.ItemTemplates(name$, group$, displayname$, objpath$, invimgpath$, imgpath$, scale#, texturepath$ = "",invimgpath2$="",Anim%=0, texflags%=9)
	Local it.ItemTemplates = New ItemTemplates, n
	
	
	;if another item shares the same object, copy it
	For it2.itemtemplates = Each ItemTemplates
		If it2\objpath = objpath And it2\obj <> 0 Then it\obj = CopyEntity(it2\obj) : Exit
	Next
	
	If it\obj = 0 Then
		If Anim<>0 Then
			it\obj = LoadAnimMesh_Strict(objpath)
			it\isAnim=True
		Else
			it\obj = LoadMesh_Strict(objpath)
			it\isAnim=False
		EndIf
		it\objpath = objpath
	EndIf
	it\objpath = objpath
	
	Local texture%
	
	If texturepath <> "" Then
		For it2.itemtemplates = Each ItemTemplates
			If it2\texpath = texturepath And it2\tex<>0 Then
				texture = it2\tex
				Exit
			EndIf
		Next
		If texture=0 Then texture=LoadTexture_Strict(texturepath,texflags%) : it\texpath = texturepath; : DebugLog texturepath
		EntityTexture it\obj, texture
		it\tex = texture
	EndIf  
	
	it\scale = scale
	ScaleEntity it\obj, scale, scale, scale, True
	
	;if another item shares the same object, copy it
	For it2.itemtemplates = Each ItemTemplates
		If it2\invimgpath = invimgpath And it2\invimg <> 0 Then
			it\invimg = it2\invimg ;CopyImage()
			If it2\invimg2<>0 Then
				it\invimg2=it2\invimg2 ;CopyImage()
			EndIf
			Exit
		EndIf
	Next
	If it\invimg=0 Then
		it\invimg = LoadImageHUDScaled(invimgpath, 64)
		it\invimgpath = invimgpath
	EndIf
	
	If (invimgpath2 <> "") Then
		If it\invimg2=0 Then
			it\invimg2 = LoadImageHUDScaled(invimgpath2, 64)
		EndIf
	Else
		it\invimg2 = 0
	EndIf
	
	it\imgpath = imgpath
	
	;If imgpath<>"" Then
	;	it\img=LoadImage(imgpath)
	;	
	;	;DebugLog imgpath
	;	
	;	If it\img<>0 Then ScaleImage(it\img, MenuScale, MenuScale)
	;EndIf
	
	it\group = group
	it\name = name
	it\displayname = GetModdedINIString(StringsFile, "Item", name)
	If it\displayname = "" Then
		it\displayname = displayname
		If it\displayname = "" Then
			it\displayname = name
		EndIf
	EndIf
	
	it\sound = 1

	HideEntity it\obj
	
	Return it
	
End Function

Const ITEMS_DATA_PATH$ = "Data\items.ini"

Function InitItemTemplates(file$)
	Local name$, group$, displayname$
	Local model$, textureoverride$, textureflags%, anim%
	Local invicon$, invicon2$
	Local document$
	Local sound%, customSoundPath$
	Local scale#
	Local hasCustomColor%, r%, g%, b%
	Local bodyregion.BodyRegions

	Local parse.ParsingStates = ParseIniBegin(file)
	While ParseIniMove(parse)
		Select parse\State
			Case PARSE_SECTION
				If name <> "" Then
					Local itt.ItemTemplates = CreateItemTemplate(name, group, displayname, model, invicon, document, scale, textureoverride, invicon2, anim, textureflags)
					If hasCustomColor Then
						EntityColor(itt\obj, r, g, b)
					EndIf
					itt\sound = sound
					itt\customSoundPath = customSoundPath
					itt\bodyregion = bodyregion
				EndIf

				name = parse\Section
				group = ""
				displayname = ""
				model = ""
				textureoverride = ""
				textureflags = 9
				anim = 0
				invicon = ""
				invicon2 = ""
				document = ""
				sound = 1
				customSoundPath = ""
				scale = 1.0
				hasCustomColor = False
				bodyregion = Null

			Case PARSE_KEY_VALUE
				Select parse\Key
					Case "group"
						group = parse\Value
					Case "display name"
						displayname = parse\Value
					Case "model"
						model = parse\Value
					Case "invicon"
						invicon = parse\Value
					Case "document"
						document = parse\Value
					Case "scale"
						scale = Float(parse\Value)
					Case "texture override"
						textureoverride = parse\Value
					Case "invicon2"
						invicon2 = parse\Value
					Case "anim"
						anim = Int(parse\Value)
					Case "texture flags"
						textureflags = Int(parse\Value)
					Case "sound"
						If parse\Value = "" Lor parse\Value = "0" Then
							sound = 0
						Else
							sound = Int(parse\Value)
							If sound = 0 Then
								customSoundPath = Lower(parse\Value)
								For itt2.ItemTemplates = Each ItemTemplates
									If itt2\customSoundPath = customSoundPath Then
										sound = itt2\sound
										Exit
									EndIf
								Next
								If sound = 0 Then sound = LoadSound_Strict(customSoundPath)
							EndIf
						EndIf
					Case "color"
						hasCustomColor = True
						r = Int(Piece(parse\Value,1,","))
						g = Int(Piece(parse\Value,2,","))
						b = Int(Piece(parse\Value,3,","))
					Case "body region"
						bodyregion = FindBodyRegion(parse\Value)
						If bodyregion = Null Then RuntimeErrorExt("Unknown body region "+Chr(34)+parse\Value+Chr(34)+" in item "+Chr(34)+name+Chr(34)+".")
					Default
						RuntimeErrorExt("Unknown key "+Chr(34)+parse\Key+Chr(34)+" in item "+Chr(34)+name+Chr(34)+".")
				End Select
		End Select
	Wend
	ParseIniEnd(parse)

	Local it.ItemTemplates,it2.ItemTemplates
	For it = Each ItemTemplates
		If (it\tex<>0) Then
			If (it\texpath<>"") Then
				For it2=Each ItemTemplates
					If (it2<>it) And (it2\tex=it\tex) Then
						it2\tex = 0
					EndIf
				Next
			EndIf
			FreeTexture it\tex : it\tex = 0
		EndIf
	Next
	
End Function 

Function FindItemTemplate.ItemTemplates(name$)
	name$ = Lower(name$)
	For itt.Itemtemplates = Each ItemTemplates
		If Lower(itt\name) = name Lor Lower(itt\displayname) = name Then
			Return itt
		End If
	Next
End Function

Const MAX_INVENTORY_SLOTS% = 20
Type Inventories
	Field Items.Items[MAX_INVENTORY_SLOTS]
	Field Size%
End Type

Type Items
	Field displayname$
	Field collider%,model%
	Field itemtemplate.ItemTemplates
	Field DropSpeed#
	
	Field r%,g%,b%,a#
	
	Field SoundChn%
	
	Field dist#, disttimer#
	
	Field state#, state2#
	
	Field Picked%,Dropped%
	
	Field invimg%
	Field xspeed#,zspeed#
	Field Inventory.Inventories
	Field ID%

	Field drinkName$
End Type 

Function CreateItem.Items(name$, x#, y#, z#)
	CatchErrors("Uncaught (CreateItem)")
	
	Local i.Items = New Items
	Local it.ItemTemplates
	
	name = Lower(name)
	
	For it.ItemTemplates = Each ItemTemplates
		If Lower(it\name) = name Then
			i\itemtemplate = it
			i\collider = CreatePivot()			
			EntityRadius i\collider, 0.01
			EntityPickMode i\collider, 1, False
			i\model = CopyEntity(it\obj,i\collider)
			i\displayname = it\displayname
			ShowEntity i\collider
			ShowEntity i\model
			Exit
		EndIf
	Next
	
	If i\itemtemplate = Null Then RuntimeErrorExt("Item template not found ("+name+")")
	
	ResetEntity i\collider		
	PositionEntity(i\collider, x, y, z, True)
	RotateEntity (i\collider, 0, Rand(360), 0)
	i\dist = EntityDistance(Collider, i\collider)
	i\DropSpeed = 0.0
	
	i\invimg = i\itemtemplate\invimg

	Local createOverriden% = False
	If CreateItem\Subscribers > 0 Then
		PrepareFunction(1)
		SetArgObj(0, &i)
		If CallHook(CreateItem) Then createOverriden = True
	EndIf

	If Not createOverriden Then
		If name="clipboard" Then
			i\Inventory = New Inventories
			i\Inventory\Size = 10
			SetAnimTime i\model,17.0
			i\invimg = i\itemtemplate\invimg2
		ElseIf name="wallet" Then
			i\Inventory = New Inventories
			i\Inventory\Size = 10
			SetAnimTime i\model,0.0
		ElseIf name="scp330" Then
			i\state = 1 Shl Rand(0, 2)
			SetAnimTime i\model, i\state + 1
		ElseIf name="musicbox" Then
			SetAnimTime i\model, 1
		ElseIf name = "snavulti" Lor name = "fineradio" Lor name = "veryfineradio" Lor name = "finenvgoggles" Then
			i\state = 101
		EndIf
	EndIf

	i\ID=LastItemID+1
	LastItemID=i\ID

	EntityType(i\collider, HIT_ITEM)
	
	CatchErrors("CreateItem")
	Return i
End Function

Const SCP294Data$ = "DATA\SCP-294.ini"

; Returns channel of dispense sound if successful
Function CreateCup%(drinkName$, x#, y#, z#)
	drinkName = Trim(Lower(drinkName))
	For i = 1 To 2
		Local prefix$ = I_Loc\Cup_OfPrefix[i] + " "
		If Left(drinkName, Min(Len(prefix),Len(drinkName))) = prefix Then
			drinkName = Right(drinkName, Len(drinkName)-Len(prefix))
		EndIf
	Next
	
	Local iniStr$ = SCP294Data
	Local loc% = -1
	Local hasOverride%
	If drinkName<>""
		For m.ActiveMods = Each ActiveMods
			Local modIniStr$ = m\Path + iniStr
			If FileType(modIniStr) = 1 Then
				Local sectionLocation = GetINISectionLocation(modIniStr, drinkName)
				If sectionLocation <> -1 Then
					iniStr = modIniStr
					loc = sectionLocation
					Exit
				EndIf
				If FileType(modIniStr + ".OVERRIDE") Then
					hasOverride = True
					Exit
				EndIf
			EndIf
		Next

		If loc = -1 And (Not hasOverride) Then
			loc = GetINISectionLocation(iniStr, drinkName)
		EndIf
	EndIf
	
	If loc <> -1 Then
		Local chn% = 0

		Local strtemp$ = GetINIString2(iniStr, loc, "dispensesound")
		If strtemp = "" Then strtemp = GetINIString2(iniStr, loc, "dispensersound")
		If strtemp<>"" Then
			chn = PlaySound_Strict (LoadTempSound(strtemp))
		EndIf
		If chn=0 Then
			chn = PlaySound_Strict (LoadTempSound("SFX\SCP\294\dispense1.ogg"))
		EndIf
		
		If GetINIInt2(iniStr, loc, "explosion")=True Then 
			ExplosionTimer = 135
			DeathMSG = GetINIString2(iniStr, loc, "deathmessage")
		EndIf
		
		strtemp$ = GetINIString2(iniStr, loc, "color")
		
		Local sep1 = Instr(strtemp, ",", 1)
		Local sep2 = Instr(strtemp, ",", sep1+1)
		Local r% = Trim(Left(strtemp, sep1-1))
		Local g% = Trim(Mid(strtemp, sep1+1, sep2-sep1-1))
		Local b% = Trim(Right(strtemp, Len(strtemp)-sep2))
		
		Local alpha# = Float(GetINIString2(iniStr, loc, "alpha",1.0))
		Local glow = GetINIInt2(iniStr, loc, "glow")
		;If alpha = 0 Then alpha = 1.0
		If glow Then alpha = -alpha
		
		CreateCup(GetProperINISectionName(iniStr, loc, drinkName), x, y, z, r,g,b,alpha)
		
		Return chn
	Else
		;out of range
		Return 0
	EndIf
End Function

Function CreateCup.Items(drinkName$, x#, y#, z#, r%, g%, b%, a#=1.0)
	CatchErrors("Uncaught (CreateCup)")

	Local i.Items = CreateItem("cup", x, y, z)

	i\drinkName = drinkName
	i\displayname = Format(I_Loc\Cup_Of, drinkName)

	i\state = 1.0
		
	i\r=r
	i\g=g
	i\b=b
	i\a=a
	
	Local liquid = CopyEntity(LiquidObj)
	ScaleEntity liquid, i\itemtemplate\scale,i\itemtemplate\scale,i\itemtemplate\scale,True
	PositionEntity liquid, EntityX(i\collider,True),EntityY(i\collider,True),EntityZ(i\collider,True)
	EntityParent liquid, i\model
	EntityColor liquid, r,g,b
	
	If a < 0 Then 
		EntityFX liquid, 1
		EntityAlpha liquid, Abs(a)
	Else
		EntityAlpha liquid, Abs(a)
	EndIf
	
	EntityShininess liquid, 1.0
	
	CatchErrors("CreateCup")
	Return i
End Function

Function RemoveItem(i.Items, inGame%=True, recurseInventory%=True)
	CatchErrors("Uncaught (RemoveItem)")
	
	If RemoveItem\Subscribers > 0 Then
		PrepareFunction(1)
		SetArgObj(0, &i)
		CallHook(RemoveItem)
	EndIf
	
	Local n%
	FreeEntity(i\model) : FreeEntity(i\collider) : i\collider = 0
	
	If i\Picked<>0 And inGame Then
		For n% = 0 To PlayerInventory\Size - 1
			If Inventory(n) = i
				DebugLog "Removed "+i\itemtemplate\name+" from slot "+n
				SetInventory(n, Null)
				Exit
			EndIf
		Next

		If i\Picked = 2 Then
			Select i\itemtemplate\name 
				Case "nvgoggles", "finenvgoggles", "supernv"
					WearingNightVision = False
				Case "gasmask", "supergasmask", "gasmask2", "gasmask3"
					WearingGasMask = False
				Case "vest", "finevest", "veryfinevest"
					WearingVest = False
				Case "hazmatsuit","hazmatsuit2","hazmatsuit3"
					WearingHazmat = False	
				Case "scp714"
					Wearing714 = Wearing714 - 1
				Case "scp1499","super1499"
					Wearing1499 = False
				Case "scp427"
					I_427\Using = I_427\Using - 1
				Case "pumpkin"
					WearingPumpkin = False
					NoTarget = False
			End Select
			If i\itemtemplate\bodyregion <> Null Then UnequipItem(i)
		EndIf
	EndIf
	If i\itemtemplate\img <> 0
		FreeImageHUDScaled i\itemtemplate\img
		i\itemtemplate\img = 0
	EndIf
	If i\Inventory <> Null Then
		If recurseInventory Then
			For n = 0 To i\Inventory\Size - 1
				If i\Inventory\Items[n] <> Null Then RemoveItem(i\Inventory\Items[n])
			Next
		EndIf
		Delete i\Inventory
	EndIf
	If i\SoundChn <> 0 Then StopChannel(i\SoundChn)
	Delete i
	
	CatchErrors("RemoveItem")
End Function


Function UpdateItems()
	CatchErrors("Uncaught (UpdateItems)")
	Local n, i.Items, i2.Items
	Local xtemp#, ytemp#, ztemp#
	Local temp%, np.NPCs
	Local pick%
	
	Local HideDist = HideDistance*0.5
	
	ClosestItem = Null
	For i.Items = Each Items
		CatchErrors("Uncaught (UpdateItem "+i\itemtemplate\name+")")
		
		If UpdateItem\Subscribers > 0 Then
			PrepareFunction(1)
			SetArgObj(0, &i)
			If CallHook(UpdateItem) Then Continue
		EndIf

		i\Dropped = 0
		
		If (Not i\Picked) Then
			If i\disttimer < MilliSecs() Then
				i\dist = EntityDistance(Camera, i\collider)
				i\disttimer = MilliSecs() + 700
			EndIf
			
			If i\dist < HideDist Then
				; ShowEntity resets the collisions.
				Local hasCollided% = EntityCollided(i\collider, HIT_MAP)

				ShowEntity i\collider
				
				If i\dist < 1.2 Then
					If ClosestItem = Null Then
						If EntityInView(i\model, Camera) Then
							If EntityVisible(i\collider,Camera) Then
								ClosestItem = i
							EndIf
						EndIf
					ElseIf ClosestItem = i Or i\dist < EntityDistance(Camera, ClosestItem\collider) Then 
						If EntityInView(i\model, Camera) Then
							If EntityVisible(i\collider,Camera) Then
								ClosestItem = i
							EndIf
						EndIf
					EndIf
				EndIf
				
				If hasCollided Then
					i\DropSpeed = 0
					i\xspeed = 0.0
					i\zspeed = 0.0
				Else
					If ShouldEntitiesFall
						pick = LinePick(EntityX(i\collider, True),EntityY(i\collider, True),EntityZ(i\collider, True),0,-10,0)
						If pick
							i\DropSpeed = i\DropSpeed - 0.0004 * FPSfactor
							TranslateEntity i\collider, i\xspeed*FPSfactor, i\DropSpeed * FPSfactor, i\zspeed*FPSfactor, True
						Else
							i\DropSpeed = 0
							i\xspeed = 0.0
							i\zspeed = 0.0
						EndIf
					Else
						i\DropSpeed = 0
						i\xspeed = 0.0
						i\zspeed = 0.0
					EndIf
				EndIf
				
				If i\dist<HideDist*0.2 Then
					For i2.Items = Each Items
						If i<>i2 And (Not i2\Picked) And i2\dist<HideDist*0.2 Then
							
							xtemp# = (EntityX(i2\collider,True)-EntityX(i\collider,True))
							ytemp# = (EntityY(i2\collider,True)-EntityY(i\collider,True))
							ztemp# = (EntityZ(i2\collider,True)-EntityZ(i\collider,True))
							
							Local ed# = (xtemp*xtemp+ztemp*ztemp)
							If ed<0.07 And Abs(ytemp)<0.25 Then
								;items are too close together, push away
								If PlayerRoom\RoomTemplate\Name	<> "room2storage" Then
									xtemp = xtemp*(0.07-ed)
									ztemp = ztemp*(0.07-ed)
									
									While Abs(xtemp)+Abs(ztemp)<0.001
										xtemp = xtemp+Rnd(-0.002,0.002)
										ztemp = ztemp+Rnd(-0.002,0.002)
									Wend
									
									TranslateEntity i2\collider,xtemp,0,ztemp,True
									TranslateEntity i\collider,-xtemp,0,-ztemp,True
								EndIf
							EndIf
						EndIf
					Next
				EndIf
				
				If EntityY(i\collider, True) < - 35.0 Then RemoveItem(i) : Continue
			Else
				HideEntity i\collider
			EndIf
		Else
			i\DropSpeed = 0
			i\xspeed = 0.0
			i\zspeed = 0.0
		EndIf
		
		Select i\itemtemplate\name
			Case "lollipop"
				If i\state > 0 Then
					i\state = i\state + FPSfactor

					If Rand(50/FPSfactor) = 1
						CameraShake = Max(CameraShake, Rnd(0.01 * i\state, 0.05 * i\state))
						If (MilliSecs() Mod 1000) < 100 Then PlaySound_Strict(CoughSFX(Rand(0,2)))
					EndIf

					If i\state > 70 * 10 Then BlurTimer = Max(BlurTimer, 1400)

					If (Not CanTeleportToHalloweenRoom()) Then
						RemoveItem(i)
					ElseIf i\state > 70 * 15 Then
						Local r.Rooms = Null
						For e.Events = Each Events
							If e\EventName = "halloweenfields" Then
								r = e\room
								Teleport(r)
								Exit
							EndIf
						Next

						If r = Null Then
							For r2.Rooms = Each Rooms
								If r2\RoomTemplate\Name = "halloweenfields" Then
									r = r2
									Teleport(r)
									CreateEvent("halloweenfields","halloweenfields",0)
									FillHalloweenPDWithBones(r)
									Exit
								EndIf
							Next
						EndIf

						If r = Null Then
							r = CreateRoom(0, ROOM1, 0, 1000, 128, 0, "halloweenfields")
							SetupTriggerBoxes(r)
							Teleport(r)
							CreateEvent("halloweenfields","halloweenfields",0)
						EndIf
						PositionEntity(Collider, r\x + 8, r\y + 0.5, r\z + 14)
						RotateEntity(Collider, 0, -80, 0)
						ResetEntity(Collider)

						Local it.Items = CreateItem("pumpkin", r\x - 14.7, r\y + 0.5, r\z + 5.0)
						it\State = -1
						RotateEntity(it\collider, 0, r\angle-50, 0)

						LightVolume = -0.1

						BlinkTimer = -10

						BlurTimer = Max(BlurTimer, 5 * 70)
						PlaySound_Strict(CoughSFX(Rand(0,2)))
						PlaySound_Strict(LoadTempSound("SFX\Halloween\LollipopTeleport.ogg"))

						RemoveItem(i)
					EndIf
				EndIf
			Case "chocolate"
				If i\state > 0 Then
					CurrStepSFX = PDSteps

					If i\state > 35 * 15 Then
						CrouchState = (i\state - 35 * 15) / (35 * 15)
					EndIf

					If i\state > 70 * 13 Then
						LightBlink = (i\State - 70 * 13) / 70 * 2
					EndIf

					If PlayerStepped Then
						Local de.Decals = CreateDecal(0, EntityX(Collider),EntityY(Collider)-0.29,EntityZ(Collider), 90, Rand(360), 0)
						de\Size = 0.2 : de\SizeChange = 0.004 : de\timer = 90000 : EntityAlpha(de\obj, 0.8) : UpdateDecals() 											
					EndIf
					i\state = i\state + FPSfactor
					BlurVolume = 1 - 70 / (i\state * 3)

					If Rand(25/FPSfactor) = 1 And (MilliSecs() Mod 1000) < 200
						PlaySound_Strict(DecaySFX(Rand(3)))
					EndIf

					If (Not CanTeleportToHalloweenRoom()) Then
						RemoveItem(i)
					ElseIf i\state > 70 * 15 Then
						RemoveItem(i)
						Local bonesInInv% = 0
						For j = 0 To PlayerInventory\Size - 1
							it.Items = Inventory(j)
							If it <> Null And it\itemtemplate\name = "bone" Then
								bonesInInv = bonesInInv + 1
								RemoveItem(it)
								If bonesInInv >= 3 Then Exit
							EndIf
						Next

						If bonesInInv > 0 Then
							PlaySound_Strict(LoadTempSound("SFX\Halloween\BonePickUp.ogg"))
						EndIf

						If bonesInInv >= 3 Then
							; Some extra SFX
							If (Not Contained106) Then
								For it2.Items = Each Items
									If it2\itemtemplate\name = "scp330" Then
										For r.Rooms = Each Rooms
											If r\RoomTemplate\Name = "914" Then
												de.Decals = CreateDecal(0, EntityX(it2\collider),EntityY(it2\collider)-0.009,EntityZ(it2\collider), 90, Rand(360), 0)
												de\Size = 0.04 : de\SizeChange = 0.0004 : de\MaxSize = 0.18 : de\timer = 90000 : EntityAlpha(de\obj, 0.8) : UpdateDecals()
												PositionEntity(it2\collider, EntityX(r\Objects[2], True), EntityY(r\Objects[2], True) - 0.4, EntityZ(r\Objects[2], True))
												RotateEntity(it2\collider, 0, r\angle + 30, 0)
												ResetEntity(it2\collider)
												de.Decals = CreateDecal(0, EntityX(it2\collider),8 * RoomScale + 0.004+Rnd(-0.001,0.001),EntityZ(it2\collider), 90, Rand(360), 0)
												de\Size = 0.08 : de\SizeChange = 0.0008 : de\MaxSize = 0.6 : de\timer = 90000 : EntityAlpha(de\obj, 0.8) : UpdateDecals()
												Exit
											EndIf
										Next
										Exit
									EndIf
								Next
							EndIf
							Continue
						EndIf

						r = Null
						e = Null
						For e.Events = Each Events
							If e\EventName = "halloweenpd" Then
								r = e\room
								Teleport(r)
								FillHalloweenPDWithBones(r)
								Exit
							EndIf
						Next

						If r = Null Then
							For r2.Rooms = Each Rooms
								If r2\RoomTemplate\Name = "halloweenpd" Then
									r = r2
									Teleport(r)
									CreateEvent("halloweenpd","halloweenpd",0)
									FillHalloweenPDWithBones(r)
									Exit
								EndIf
							Next
						EndIf

						If r = Null Then
							r = CreateRoom(0, ROOM1, 8, 1500, 128, 0, "halloweenpd")
							SetupTriggerBoxes(r)
							Teleport(r)
							CreateEvent("halloweenpd","halloweenpd",0)
						EndIf

						If e = Null Then
							For e.Events = Each Events
								If e\EventName = "halloweenpd" Then Exit
							Next
						EndIf
						e\EventState3 = bonesInInv
						If bonesInInv > 0 Then
							Msg = Format(I_Loc\MessageItem_Bonefragment, e\EventState3, e\EventState)
							MsgTimer = 70*5
						EndIf

						e\img = LoadImage_Strict("GFX\Halloween\blinkmortal.pd")
						LoadEventSound(e, "SFX\Room\Halloween\PD\blink.ogg")

						PositionEntity(Collider, r\x + 1470 * RoomScale, r\y + 112 * RoomScale + 0.2, r\z + -536 * RoomScale)
						ResetEntity(Collider)
						PositionEntity(Curr106\Collider, EntityX(Collider), EntityY(Collider) + 0.2, EntityZ(Collider))
						RotateEntity(Curr106\Collider, 0, EntityYaw(Collider) + 180, 0)
						If SelectedDifficulty\aggressiveNPCs Then
							MoveEntity(Curr106\Collider, 0, 0, -5)
						Else
							MoveEntity(Curr106\Collider, 0, 0, -9.5)
						EndIf
						ResetEntity(Curr106\Collider)

						PlaySound_Strict(Use914SFX)
						PlaySound_Strict(OldManSFX(5))

						If Curr106\TextureID <> 1 Then
							ChangeNPCTextureID(Curr106, 1)
						EndIf

						LightVolume = -0.1
						BlinkTimer = -10	
					EndIf
				EndIf
			Case "boneflute"
				i\state = Max(0, i\state - FPSfactor)
			Case "musicbox"
				; Mask 1: Non-functional (coarse)
				; Mask 2: Inversed direction (1:1)
				; Mask 4: Infinite playback (fine)
				; Mask 8: Sped-up playback (very fine)
				If (i\state And 8) <> 0 Then
					i\state2 = Max(1, (Sqr(i\state2) + FPSfactor / 3000) ^ 2)
					If i\state2 > 3 And Rand(Max(1, (7000 - (i\state2 - 3) * 7000) / FPSfactor)) = 1 Then
						Local snd% = LoadTempSound("SFX\General\Glassbreak.ogg")
						Local d.Decals
						If i\Picked Then
							d = CreateDecal(0, EntityX(Collider), EntityY(Collider) - 0.29, EntityZ(Collider), 90, Rand(360), 0)
							Local em.Emitter = SetEmitter(Camera, ParticleEffect[1], True)
							RotateEntity(em\owner, 0, EntityYaw(Camera), 0)
							MoveEntity(em\owner, 0, 0, 0.1)
							PlaySound_Strict(snd)
							PlaySound_Strict(DamageSFX(2))
							If KillTimer >= 0 Then
								If SelectedItem = i Then
									DeathMSG = I_Loc\DeathMessage_Musicbox
									Kill() : KillAnim = 0
								Else
									DeathMSG = I_Loc\DeathMessage_Musicbox
									Injuries = Injuries + 2
									If Injuries > 4 Then
										Kill()
									EndIf
								EndIf
							EndIf
							CameraShake = CameraShake + 5
						Else
							d = CreateDecal(0, EntityX(i\collider, True), EntityY(i\collider, True) - 0.002, EntityZ(i\collider, True), 90, Rand(360), 0)
							SetEmitter(i\collider, ParticleEffect[1], True)
							PlaySound2(snd, Camera, d\obj)
							Local dist# = EntityDistance(i\collider, Collider)
							If dist < 2.5 And EntityVisible(i\collider, Collider) Then
								Local strength# = 1 - dist / 2.5
								UpdateChannelVolumeWithSubtitles(PlaySound_Strict(DamageSFX(2)), strength)
								If KillTimer >= 0 Then
									DeathMSG = I_Loc\DeathMessage_Musicbox
									Injuries = Injuries + strength
									If Injuries > 4 Then
										KillFallAwayFrom(i\collider)
									EndIf
								EndIf
								CameraShake = CameraShake + strength * 3
							EndIf
						EndIf
						d\Size = 0.3 : ScaleSprite(d\obj, d\Size, d\Size)
						MusicBoxPitch = 0
						RemoveItem(i)
						Continue
					EndIf
				Else If i <> SelectedItem Then
					i\state2 = 0
				EndIf
				If SelectedItem = Null Lor SelectedItem\itemtemplate\name <> "musicbox" Then MusicBoxPitch = 0 : MusicBoxHandleAngle = MusicBoxNextKey * 120
				If i = SelectedItem Then ; Managed by SelectedItem update.
				Else If i <> SelectedItem And (i\state And 4) <> 0 Then
					SetAnimTime(i\model, 5 + ((118 + AnimTime(i\model) - 5 + (1 - (i\state And 2)) * FPSfactor / 4 * (1 + ((i\state And 8) <> 0) * (i\state2 ^ 2 - 1))) Mod 59))
					ResumeChannel(i\SoundChn)
					If MusicBoxSFX = 0 Then
						MusicBoxSFX = LoadSound_Strict("SFX\Christmas\musicbox.ogg")
					EndIf
					i\SoundChn = LoopSound2(MusicBoxSFX, i\SoundChn, Camera, i\collider, 4)
					If i\Picked Then ChannelPan(i\SoundChn, 0) : ChannelVolume(i\SoundChn, SFXVolume * 0.8)
					If i\state And 8 Then
						ChannelPitch(i\SoundChn, i\state2 * MusicBoxDefaultPitch)
					Else
						ChannelPitch(i\SoundChn, MusicBoxDefaultPitch)
					EndIf
				Else If ChannelPlaying(i\SoundChn) Then
					PauseChannel(i\SoundChn)
				EndIf
		End Select
	Next

	CatchErrors("Update items")

	If LostHands Then ClosestItem = Null
	
	If ClosestItem <> Null And MouseHit1 Then PickItem(ClosestItem)
End Function

Function PickItem(item.Items)
	If item\Picked Then RuntimeErrorExt("Trying to pick up already picked up item "+item\itemtemplate\name+".")

	Select item\itemtemplate\name
		Case "note2536"
			If SelectedItem <> item Then
				SelectedItem = item
				PlaySound_Strict(PickSFX(0))
			EndIf
			Return
	End Select

	Local n% = 0
	Local canpickitem = True
	Local fullINV% = True
	
	For n% = 0 To PlayerInventory\Size - 1
		If Inventory(n)=Null
			fullINV = False
			Exit
		EndIf
	Next
	
	If WearingHazmat > 0 Then
		Msg = I_Loc\MessageItem_HazmatNopickup
		MsgTimer = 70*5
		Return
	EndIf
	
	CatchErrors("Uncaught (PickItem)")
	If (Not fullINV) Then
		For n% = 0 To PlayerInventory\Size - 1
			If Inventory(n) = Null Then
				If PickItem\Subscribers > 0 Then
					PrepareFunction(1)
					SetArgObj(0, &item)
					If CallHook(PickItem) Then Exit
				EndIf

				Select item\itemtemplate\name
					Case "scp1123"
						If Wearing714 = 0 Then
							If PlayerRoom\RoomTemplate\Name <> "room1123" Then
								ShowEntity Light
								LightFlash = 7
								PlaySound_Strict(LoadTempSound("SFX\SCP\1123\Touch.ogg"))		
								DeathMSG = I_Loc\DeathMessage_1123
								Kill()
							EndIf
							For e.Events = Each Events
								If e\eventname = "room1123" Then 
									If e\eventstate = 0 Then
										ShowEntity Light
										LightFlash = 3
										PlaySound_Strict(LoadTempSound("SFX\SCP\1123\Touch.ogg"))
									EndIf
									e\eventstate = Max(1, e\eventstate)
									
									Exit
								EndIf
							Next
						EndIf
						
						Return
					Case "killbat"
						If item\state Then
							If SteamActive And (Not UsedConsole) Then Steam_Achieve("AchvHlwnEye")
							Msg = I_Loc\MessageItem_066Killbat
							MsgTimer = 70*7
						Else
							ShowEntity Light
							LightFlash = 1.0
							PlaySound_Strict(IntroSFX(11))
							If PlayerRoom\RoomTemplate\Name = "914" And EntityDistance(Collider, PlayerRoom\Objects[3]) < 1 Then
								DeathMSG = I_Loc\DeathMessage_Killbat
							Else
								DeathMSG = I_Loc\DeathMessage_KillbatOutside
							EndIf
							Kill()
						EndIf
					Case "scp148"
						GiveAchievement(Achv148)	
					Case "scp513"
						GiveAchievement(Achv513)
					Case "scp860"
						GiveAchievement(Achv860)
					Case "key6"
						GiveAchievement(AchvOmni)
					Case "veryfinevest"
						Msg = I_Loc\MessageItem_VestHeavy
						MsgTimer = 70*6
						Exit
					Case "firstaid", "finefirstaid", "veryfinefirstaid", "firstaid2"
						item\state = 0
					Case "snavulti"
						GiveAchievement(AchvSNAV)
					Case "hazmatsuit", "hazmatsuit2", "hazmatsuit3", "vest","finevest"
						If CanUseItem(item) Then
							SelectedItem = item
						Else
							MsgTimer = 70 * 5
							Return
						EndIf
					Case "scp330"
						If IsHalloween And SteamActive And (Not UsedConsole) Then Steam_SetStatInt("has_grabbed_candy", 1)
						If item\state = -1 Then
							; Empty, allow it to be picked up
						ElseIf item\state = -3 Then
							If Wearing714 Then
								SliceOffHands()
							Else
								Msg = I_Loc\MessageItem_Scp330Nouse
								MsgTimer = 70 * 10
							EndIf
							Return	
						ElseIf PopCount(item\state) < 3 Lor item\state = -2 Then
							Local candy%
							If item\state = -2 Then
								candy = Rand(0, 2)
							Else
								; Reseed to to deterministically bind candy order to seed to make it more obvious that save-scumming to get all three types is not possible.
								SeedRnd GetRandomSeed()
								Local candyStart% = Rand(0, 2), candyMask%
								For i% = 0 To 2
									candy = (candyStart + i) Mod 3
									candyMask = 1 Shl candy
									If Not (item\state And candyMask) Then Exit
								Next
								item\state = item\state Or candyMask
								SetAnimTime item\model, item\state + 1
							EndIf
							Select candy
								Case 0
									item = CreateItem("eyecandy", EntityX(Collider), EntityY(Collider), EntityZ(Collider))
								Case 1
									item = CreateItem("lollipop", EntityX(Collider), EntityY(Collider), EntityZ(Collider))
								Case 2
									item = CreateItem("chocolate", EntityX(Collider), EntityY(Collider), EntityZ(Collider))
							End Select
						Else
							SliceOffHands()
							Return
						EndIf
					Case "bone"
						For e.Events = Each Events
							If e\EventName = "halloweenpd" And PlayerRoom = e\room Then
								If e\EventState3 <= e\EventState Then
									e\EventState3 = e\EventState3 + 1
									PlaySound_Strict(LoadTempSound("SFX\Halloween\BonePickUp.ogg"))
									RemoveItem(item)
									Msg = Format(I_Loc\MessageItem_Bonefragment, e\EventState3, e\EventState)
									MsgTimer = 70*5

									If e\EventState3 = e\EventState Then
										item = CreateItem("boneflute", EntityX(Collider), EntityY(Collider), EntityZ(Collider))
										Curr106\State = 10000
										Curr106\Idle = False
										TeleportFromHalloweenRoom()
										If SteamActive And (Not UsedConsole) Then Steam_Achieve("AchvHlwnBar")
									Else
										Return
									EndIf
								EndIf
								Exit
							EndIf
						Next
				End Select
				
				PlayPickSound(item)
				item\Picked = True
				item\Dropped = -1
				
				item\itemtemplate\found=True
				If item\Inventory <> Null Then
					For i% = 0 To item\Inventory\Size-1
						If item\Inventory\Items[i] <> Null Then
							item\Inventory\Items[i]\itemtemplate\found = True
						EndIf
					Next
				EndIf

				SetInventory(n, item)
				HideEntity(item\collider)
				Exit
			EndIf
		Next
	Else
		Msg = I_Loc\MessageItem_Full
		MsgTimer = 70 * 5
	EndIf
	CatchErrors("PickItem")
End Function

Function SliceOffHands()
	Local pvt% = CreatePivot()
	EntityParent(pvt, Camera, False)
	EntityParent(pvt, 0, True)
	MoveEntity(pvt, 0.1, -0.1, 0.2)
	Local item.Items = CreateItem("hand", EntityX(pvt), EntityY(pvt), EntityZ(pvt))
	ScaleEntity(item\model, -item\itemtemplate\scale, item\itemtemplate\scale, item\itemtemplate\scale, True)
	RotateEntity(item\collider, 0, EntityYaw(Camera) - 90, 0)
	MoveEntity(pvt, -0.2, -0.2, -0.2)
	item = CreateItem("hand", EntityX(pvt), EntityY(pvt), EntityZ(pvt))
	RotateEntity(item\collider, 0, EntityYaw(Camera) + 90 + Rnd(10, 45), 0)
	Bloodloss = Max(Bloodloss, 50)
	Injuries = Max(Injuries, 25)
	BlurTimer = 10 * 70
	CameraShake = 3
	LostHands = True
	If Wearing714 Then
		For n% = 0 To PlayerInventory\Size-1
			If Inventory(n) <> Null And Inventory(n)\itemtemplate\name = "scp714" And Inventory(n)\Picked = 2 Then
				Local it.Items = Inventory(n)
				DropItem(it)
				PositionEntity(it\collider, EntityX(item\collider, True), EntityY(item\collider, True), EntityZ(item\collider, True), True)
			EndIf
		Next
	EndIf
	DeathMSG = I_Loc\DeathMessage_330
	PlaySound_Strict(LoadTempSound("SFX\General\Slash1.ogg"))
	FreeEntity(pvt)
End Function

Function DropItem(item.Items,playdropsound%=True)
	Local check% = True
	If CanDropItem\Subscribers > 0 Then
		PrepareFunction(1)
		SetArgObj(0, &item)
		Select CallHook(CanDropItem)
			Case 0
				Return
			Case 1
				check = False
		End Select
	EndIf

	If check And WearingHazmat > 0 Then
		Msg = I_Loc\MessageItem_HazmatNodrop
		MsgTimer = 70*5
		Return
	EndIf
	
	CatchErrors("Uncaught (DropItem)")
	If playdropsound Then
		PlayPickSound(item)
	EndIf
	
	item\Dropped = 1
	
	EntityParent(item\collider, 0)
	ShowEntity(item\collider)
	PositionEntity(item\collider, EntityX(Camera), EntityY(Camera), EntityZ(Camera), True)
	RotateEntity(item\collider, EntityPitch(Camera), EntityYaw(Camera)+Rnd(-20,20), 0, True)
	MoveEntity(item\collider, 0, -0.1, 0.1, True)
	RotateEntity(item\collider, 0, EntityYaw(Camera)+Rnd(-110,110), 0, True)
	
	ResetEntity (item\collider)
	
	If OtherOpen <> Null Then
		For z% = 0 To OtherOpen\Inventory\Size - 1
			If OtherOpen\Inventory\Items[z] = item Then
				OtherOpen\Inventory\Items[z] = Null
				Exit
			EndIf
		Next
	Else
		For z% = 0 To PlayerInventory\Size - 1
			If Inventory(z) = item Then
				SetInventory(z, Null)
				Exit
			EndIf
		Next
	EndIf

	If DropItem\Subscribers > 0 Then
		PrepareFunction(1)
		SetArgObj(0, &item)
		If CallHook(DropItem) Then item\Picked = False : Return
	EndIf

	If item\Picked = 2 Then
		Select item\itemtemplate\name
			Case "gasmask", "supergasmask", "gasmask3"
				WearingGasMask = False
			Case "hazmatsuit",  "hazmatsuit2", "hazmatsuit3"
				WearingHazmat = False
			Case "vest", "finevest"
				WearingVest = False
			Case "nvgoggles", "supernv", "finenvgoggles"
				CameraFogFar = StoredCameraFogFar : WearingNightVision = False
			Case "scp714"
				Wearing714 = Wearing714 - 1
			Case "scp1499","super1499"
				Wearing1499 = False
			Case "scp427"
				I_427\Using = I_427\Using - 1
			Case "pumpkin"
				WearingPumpkin = False
				NoTarget = False
		End Select
		If item\itemtemplate\bodyregion <> Null Then UnequipItem(item)
	EndIf
	item\Picked = False
	
	CatchErrors("DropItem")
	
End Function

;Update any ailments inflicted by SCP-294 drinks.
Function Update294()
	CatchErrors("Uncaught (Update294)")
	
	If CameraShakeTimer > 0 Then
		CameraShakeTimer = Max(CameraShakeTimer - (FPSfactor/70), 0)
		CameraShake = 2
	EndIf
	
	If VomitTimer > 0 Then
		DebugLog VomitTimer
		VomitTimer = VomitTimer - (FPSfactor/70)
		
		If (MilliSecs() Mod 1600) < Rand(200, 400) Then
			If BlurTimer = 0 Then BlurTimer = Rnd(10, 20)*70
			CameraShake = Rnd(0, 2)
		EndIf
		
;		If (MilliSecs() Mod 1000) < Rand(1200) Then 
		
		If Rand(50/FPSfactor) = 1 And (MilliSecs() Mod 4000) < 200 Then PlaySound_Strict(CoughSFX(Rand(0,2)))
		
		;Regurgitate when timer is below 10 seconds. (ew)
		If VomitTimer < 10 And Rnd(0, 500 * VomitTimer / FPSfactor) < 2 Then
			If (Not ChannelPlaying(VomitCHN)) And (Not Regurgitate) Then
				VomitCHN = PlaySound_Strict(LoadTempSound("SFX\SCP\294\Retch" + Rand(1, 2) + ".ogg"))
				Regurgitate = MilliSecs() + 50
			EndIf
		EndIf
		
		If Regurgitate > MilliSecs() And Regurgitate <> 0 Then
			mouse_y_speed_1 = mouse_y_speed_1 + 1.0
		Else
			Regurgitate = 0
		EndIf
		
	ElseIf VomitTimer < 0 Then ;vomit
		VomitTimer = VomitTimer - (FPSfactor/70)
		
		If VomitTimer > -5 Then
			If (MilliSecs() Mod 400) < 50 Then CameraShake = 4 
			mouse_x_speed_1 = 0.0
			Playable = False
		Else
			Playable = True
		EndIf
		
		If (Not Vomit) Then
			BlurTimer = 40 * 70
			VomitSFX = LoadSound_Strict("SFX\SCP\294\Vomit.ogg")
			VomitCHN = PlaySound_Strict(VomitSFX)
			PrevInjuries = Injuries
			PrevBloodloss = Bloodloss
			Injuries = Injuries + 1.5
			Bloodloss = Bloodloss + 70
			EyeIrritation = 9 * 70
			
			Local pvt = CreatePivot()
			PositionEntity(pvt, EntityX(Camera), EntityY(Collider) - 0.05, EntityZ(Camera))
			TurnEntity(pvt, 90, 0, 0)
			EntityPick(pvt, 0.3)
			Local de.decals = CreateDecal(5, PickedX(), PickedY() + 0.005, PickedZ(), 90, 180, 0)
			de\Size = 0.001 : de\SizeChange = 0.001 : de\MaxSize = 0.6 : EntityAlpha(de\obj, 1.0) : EntityColor(de\obj, 0.0, Rnd(200, 255), 0.0) : ScaleSprite de\obj, de\size, de\size
			FreeEntity pvt
			Vomit = True
		EndIf
		
		UpdateDecals()
		
		mouse_y_speed_1 = mouse_y_speed_1 + Max((1.0 + VomitTimer / 10), 0.0)
		
		If VomitTimer < -15 Then
			FreeSound_Strict(VomitSFX)
			VomitTimer = 0
			If KillTimer >= 0 Then
				PlaySound_Strict(BreathSFX(0,0))
			EndIf
			Injuries = PrevInjuries
			Bloodloss = PrevBloodloss
			Vomit = False
		EndIf
	EndIf
	
	CatchErrors("Update294")
End Function

Function PlayPickSound(item.Items)
	Local usedSound%
	If item\itemtemplate\customSoundPath = "" Then
		If item\itemtemplate\sound = 66 Then Return
		usedSound = PickSFX(item\itemtemplate\sound)
	Else
		usedSound = item\itemtemplate\sound
	EndIf
	PlaySound_Strict(usedSound)
End Function

Function FindItem.Items(name$)
	For it.Items = Each Items
		If (Not it\Picked) And it\itemtemplate\name = name Then Return it
	Next
	Return Null
End Function

Function FindItemByGroup.Items(group$)
	For it.Items = Each Items
		If (Not it\Picked) And it\itemtemplate\group = group Then Return it
	Next
	Return Null
End Function

Function CountItems%(inv.Inventories)
	Local count% = 0
	For i%=0 To inv\Size-1
		If inv\Items[i] <> Null Then count = count + 1
	Next
	Return count
End Function

Function PlayerHasItem%(name$)
	For n%=0 To PlayerInventory\Size-1
		If Inventory(n) = Null Then Continue
		If Inventory(n)\itemtemplate\name = name Then Return True
		If Inventory(n)\Inventory <> Null Then
			For m%=0 To Inventory(n)\Inventory\Size-1
				If Inventory(n)\Inventory\Items[m] = Null Then Continue
				If Inventory(n)\Inventory\Items[m]\itemtemplate\name = name Then Return True
			Next
		EndIf
	Next
	Return False
End Function

Function PlayerHasItemFromGroup%(group$)
	For n%=0 To PlayerInventory\Size-1
		If Inventory(n) = Null Then Continue
		If Inventory(n)\itemtemplate\group = group Then Return True
		If Inventory(n)\Inventory <> Null Then
			For m%=0 To Inventory(n)\Inventory\Size-1
				If Inventory(n)\Inventory\Items[m] = Null Then Continue
				If Inventory(n)\Inventory\Items[m]\itemtemplate\group = group Then Return True
			Next
		EndIf
	Next
	Return False
End Function


;~IDEal Editor Parameters:
;~F#B#1E
;~C#Blitz3D