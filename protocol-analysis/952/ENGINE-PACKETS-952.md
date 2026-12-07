# 950 -> 952 protocol port: engine packet status

Generated from static analysis of the original 950 and 952 WIN64 clients. Method validated by reproducing all 352 sizes of the 950 tables and the engine's IF_BUTTON/OPPLAYER/OPLOC/OPNPC/OPOBJ option lists exactly.

* **opcode confidence high**: anchored by handler-binding order (server, 213-long identical run), client layout order (runs >= 5), or option tables.
* **layout same**: the 952 parser/sender is instruction-for-instruction identical to 950, so the engine encoder/decoder can be reused.
* **CHANGED**: the code differs; Jagex reorders fields and byte transforms per build, so the field layout must be re-derived from the 952 code before use.

## Server -> client (engine ServerPacket enum)

| Packet | 950 | 952 | size | opcode | layout | status |
|---|---|---|---|---|---|---|
| STORE_SERVERPERM_VARCS_ACK | 136 | 211 | 0 | high | same | ready |
| IF_OPENTOP | 1 | 36 | 19 | high | same | ready |
| UPDATE_FRIENDLIST | 3 | 27 | -2 | high | same | ready |
| UPDATE_IGNORELIST | 10 | 69 | -2 | high | same | ready |
| MESSAGE_PRIVATE_ECHO | 15 | 101 | -2 | high | same | ready |
| CHAT_FILTER_SETTINGS_PRIVATECHAT | 40 | 73 | 1 | high | unknown | needs layout |
| CHAT_FILTER_SETTINGS | 62 | 70 | 2 | high | unknown | needs layout |
| MESSAGE_PRIVATE | 78 | 37 | -2 | high | same | ready |
| MESSAGE_PUBLIC | 89 | 64 | -1 | high | same | ready |
| VARP_LARGE | 4 | 56 | 6 | high | CHANGED | needs layout |
| VARP_LONG | 165 | 208 | 10 | high | CHANGED | needs layout |
| UPDATE_RUNWEIGHT | 7 | 28 | 2 | high | unknown | needs layout |
| UPDATE_INV_FULL | 9 | 97 | -2 | high | CHANGED | needs layout |
| UPDATE_RUNENERGY | 21 | 55 | 1 | high | unknown | needs layout |
| RESET_CLIENT_VARCACHE | 23 | 50 | 0 | high | same | ready |
| IF_SETEVENTS | 24 | 104 | 12 | high | CHANGED | needs layout |
| VARBIT_SMALL | 28 | 89 | 3 | high | CHANGED | needs layout |
| CLIENT_SETVARCSTR_SMALL | 30 | 25 | -1 | high | CHANGED | needs layout |
| UPDATE_REBOOT_TIMER | 31 | 59 | 2 | high | unknown | needs layout |
| MESSAGE_GAME | 33 | 24 | -1 | high | same | ready |
| RUNCLIENTSCRIPT | 35 | 26 | -2 | high | same | ready |
| PLAYER_INFO | 36 | 85 | -2 | high | same | ready |
| IF_SETPLAYERMODEL_OTHER | 37 | 114 | 10 | high | CHANGED | needs layout |
| IF_SETPLAYERHEAD | 38 | 6 | 4 | high | CHANGED | needs layout |
| CLIENT_SETVARCBIT_SMALL | 48 | 18 | 3 | high | CHANGED | needs layout |
| UPDATE_INV_PARTIAL | 50 | 30 | -2 | high | CHANGED | needs layout |
| REBUILD_REGION | 5 | 33 | -2 | high | CHANGED | needs layout |
| REBUILD_NORMAL | 63 | 66 | -2 | high | CHANGED | needs layout |
| IF_SETHIDE | 67 | 31 | 5 | high | CHANGED | needs layout |
| IF_SETPLAYERMODEL_SELF | 101 | 45 | 4 | high | same | ready |
| IF_CLOSESUB | 69 | 0 | 4 | high | same | ready |
| VARP_SMALL | 79 | 65 | 3 | high | CHANGED | needs layout |
| CLIENT_SETVARCSTR_LARGE | 81 | 105 | -2 | high | CHANGED | needs layout |
| VARBIT_LARGE | 82 | 79 | 6 | high | CHANGED | needs layout |
| UPDATE_GE_OFFER | 84 | 53 | 36 | high | CHANGED | needs layout |
| CLIENT_SETVARCBIT_LARGE | 87 | 98 | 6 | high | CHANGED | needs layout |
| UPDATE_STAT | 92 | 121 | 6 | high | CHANGED | needs layout |
| PLAYER_OPTION | 99 | 17 | -1 | high | CHANGED | needs layout |
| IF_OPENSUB | 100 | 119 | 23 | high | CHANGED | needs layout |
| IF_OPENSUB_ACTIVE_NPC | 42 | 80 | 25 | high | CHANGED | needs layout |
| IF_SETTEXT | 115 | 43 | -2 | high | CHANGED | needs layout |
| CLIENT_SETVARC_LARGE | 119 | 11 | 6 | high | CHANGED | needs layout |
| CLIENT_SETVARC_SMALL | 126 | 74 | 3 | high | CHANGED | needs layout |
| WORLDLIST_FETCH_REPLY | 129 | 131 | -2 | high | same | ready |
| SERVER_TICK_END | 160 | 158 | 0 | high | CHANGED | needs layout |
| PLAYER_APPEARANCE_PREVIEW | 163 | 201 | -2 | high | same | ready |
| LOGOUT_FULL | 202 | 198 | 0 | high | CHANGED | needs layout |
| ENVIRONMENT_OVERRIDE | 209 | 173 | -1 | high | same | ready |
| NO_TIMEOUT | 183 | 137 | 0 | high | unknown | needs layout |
| TELEMETRY_GRID_FULL | 185 | 209 | -2 | high | same | ready |
| TELEMETRY_GRID_VALUES | 130 | 225 | -2 | high | same | ready |
| UPDATE_FRIENDS_CHAT | 29 | 62 | -2 | high | same | ready |
| CLANCHANNEL_FULL | 64 | 88 | -2 | high | same | ready |
| CLANSETTINGS_FULL | 66 | 39 | -2 | high | same | ready |
| MESSAGE_CLANCHANNEL | 22 | 57 | -1 | high | same | ready |
| PLAYER_GROUP_FULL | 210 | 177 | -2 | high | same | ready |
| PLAYER_GROUP_MEMBER_VARS | 140 | 219 | -2 | high | same | ready |
| MESSAGE_FRIENDS_CHAT | 60 | 93 | -1 | high | same | ready |
| MUSIC | 107 | 124 | 5 | high | CHANGED | needs layout |
| MUSIC_JINGLE | 105 | 42 | 5 | high | CHANGED | needs layout |
| LOC_ADD_CHANGE | 11 | 19 | -1 | high | CHANGED | needs layout |
| LOC_DEL | 26 | 83 | 2 | high | CHANGED | needs layout |
| UPDATE_ZONE_PARTIAL_FOLLOWS | 96 | 29 | 3 | high | unknown | needs layout |
| OBJ_ADD | 51 | 123 | 6 | high | CHANGED | needs layout |
| OBJ_DEL | 109 | 125 | 4 | medium | CHANGED | needs opcode |
| OBJ_COUNT | 70 | 185 | 8 | medium | CHANGED | needs opcode |
| NPC_INFO | 80 | 109 | -2 | high | same | ready |
| MAP_PROJANIM | 114 | 35 | 20 | high | same | ready |
| HOUSING_PREVIEW_CLEAR | 131 | 213 | 0 | high | same | ready |
| HOUSING_PREVIEW_LOC | 135 | 206 | -1 | high | CHANGED | needs layout |
| HOUSING_PREVIEW_SETUP | 216 | 204 | 14 | high | CHANGED | needs layout |
| HINT_ARROW | 98 | 75 | 14 | high | CHANGED | needs layout |
| CAM_MOVETO | 90 | 68 | 6 | high | CHANGED | needs layout |
| CAM_LOOKAT | 52 | 32 | 6 | high | CHANGED | needs layout |
| CAM_RESET | 72 | 44 | 0 | high | same | ready |
| MAP_ANIM | 14 | 127 | 11 | high | same | ready |
| LOC_ANIM | 75 | 40 | 7 | high | CHANGED | needs layout |
| VORBIS_SOUND | 54 | 112 | 10 | high | CHANGED | needs layout |
| VORBIS_SPEECH_SOUND | 44 | 77 | 8 | high | same | ready |

## Client -> server (engine decoders)

| Packet | 950 | 952 | size | opcode | layout | status |
|---|---|---|---|---|---|---|
| BOOTSTRAP_BLOB_28 | 28 | 17 | 4 | high | CHANGED | needs layout |
| BOOTSTRAP_CONTROL_82 | 82 | ? | 4 | unresolved | - | needs opcode |
| CLOSE_MODAL | 5 | 96 | 0 | high | same | ready |
| COMPONENT_VALUE | 124 | 128 | 11 | high | same | ready |
| DISPLAY_STATE_106 | 106 | 31 | 5 | high | same | ready |
| FRIENDCHAT_JOIN | 74 | 58 | -1 | high | same | ready |
| FRIENDCHAT_KICK | 55 | 94 | -1 | high | same | ready |
| FRIENDLIST_ADD | 4 | 55 | -1 | high | same | ready |
| FRIENDLIST_DEL | 50 | 23 | -1 | high | same | ready |
| GE_ITEM_SELECT | 32 | 27 | 2 | high | same | ready |
| HOUSING_PLACE | 128 | 45 | 5 | high | CHANGED | needs layout |
| IF_BUTTON1 | 18 | 8 | 9 | high | unknown | needs layout |
| IF_BUTTON10 | 59 | 64 | 9 | high | unknown | needs layout |
| IF_BUTTON2 | 122 | 15 | 9 | high | unknown | needs layout |
| IF_BUTTON3 | 89 | 18 | 9 | high | unknown | needs layout |
| IF_BUTTON4 | 100 | 48 | 9 | high | unknown | needs layout |
| IF_BUTTON5 | 81 | 59 | 9 | high | unknown | needs layout |
| IF_BUTTON6 | 126 | 130 | 9 | high | unknown | needs layout |
| IF_BUTTON7 | 49 | 127 | 9 | high | unknown | needs layout |
| IF_BUTTON8 | 66 | 21 | 9 | high | unknown | needs layout |
| IF_BUTTON9 | 31 | 42 | 9 | high | unknown | needs layout |
| IF_DRAG | 12 | 1 | 18 | high | CHANGED | needs layout |
| IGNORELIST_ADD | 111 | 118 | -1 | high | same | ready |
| IGNORELIST_DEL | 1 | 79 | -1 | high | same | ready |
| LAYOUT_UPLOAD | 14 | 103 | -2 | high | same | ready |
| MAP_BUILD_COMPLETE | 98 | 66 | 4 | high | CHANGED | needs layout |
| MESSAGE_PRIVATE | 72 | 65 | -2 | high | same | ready |
| MESSAGE_PUBLIC | 87 | 87 | -1 | high | same | ready |
| MOVE_GAMECLICK | 88 | 81 | 5 | high | CHANGED | needs layout |
| MOVE_MINIMAPCLICK | 78 | 50 | 18 | high | CHANGED | needs layout |
| NO_TIMEOUT | 104 | 107 | 0 | high | CHANGED | needs layout |
| OPHELD_ON_HELD | 69 | 85 | 18 | high | CHANGED | needs layout |
| OPLOC1 | 34 | 38 | 9 | high | unknown | needs layout |
| OPLOC2 | 48 | 105 | 9 | high | unknown | needs layout |
| OPLOC3 | 24 | 62 | 9 | high | unknown | needs layout |
| OPLOC4 | 41 | 9 | 9 | high | unknown | needs layout |
| OPLOC5 | 73 | 90 | 9 | high | unknown | needs layout |
| OPLOC6 | 79 | 88 | 9 | high | unknown | needs layout |
| OPLOCT | 90 | 43 | 18 | high | CHANGED | needs layout |
| OPNPC1 | 60 | 119 | 3 | high | unknown | needs layout |
| OPNPC2 | 92 | 57 | 3 | high | unknown | needs layout |
| OPNPC3 | 27 | 33 | 3 | high | unknown | needs layout |
| OPNPC4 | 107 | 56 | 3 | high | unknown | needs layout |
| OPNPC5 | 13 | 46 | 3 | high | unknown | needs layout |
| OPNPC6 | 36 | 115 | 3 | high | unknown | needs layout |
| OPNPCT | 19 | 41 | 12 | high | CHANGED | needs layout |
| OPOBJ1 | 127 | 125 | 8 | high | unknown | needs layout |
| OPOBJ2 | 103 | 83 | 8 | high | unknown | needs layout |
| OPOBJ3 | 22 | 26 | 8 | high | unknown | needs layout |
| OPOBJ4 | 56 | 92 | 8 | high | unknown | needs layout |
| OPOBJ5 | 52 | 70 | 8 | high | unknown | needs layout |
| OPOBJ6 | 113 | 29 | 8 | high | unknown | needs layout |
| OPOBJT | 112 | 30 | 17 | high | CHANGED | needs layout |
| OPPLAYER1 | 20 | 49 | 3 | high | same | ready |
| OPPLAYER10 | 58 | 97 | 3 | high | same | ready |
| OPPLAYER2 | 46 | 86 | 3 | high | same | ready |
| OPPLAYER3 | 71 | 117 | 3 | high | same | ready |
| OPPLAYER4 | 39 | 71 | 3 | high | same | ready |
| OPPLAYER5 | 37 | 11 | 3 | high | same | ready |
| OPPLAYER6 | 94 | 116 | 3 | high | same | ready |
| OPPLAYER7 | 51 | 51 | 3 | high | same | ready |
| OPPLAYER8 | 63 | 61 | 3 | high | same | ready |
| OPPLAYER9 | 117 | 102 | 3 | high | same | ready |
| OPPLAYERT | 102 | 110 | 12 | high | CHANGED | needs layout |
| RESUME_PAUSEBUTTON | 11 | 109 | 0 | high | same | ready |
| RESUME_PAUSEBUTTON_DIALOGUE | 101 | 68 | 6 | high | CHANGED | needs layout |
| RESUME_P_COUNTDIALOG | 120 | 32 | 8 | high | same | ready |
| RESUME_P_INTCOUNTDIALOG | 114 | 36 | 4 | high | same | ready |
| RESUME_P_NAMEDIALOG | 53 | 99 | -1 | high | same | ready |
| RESUME_P_STRINGDIALOG | 17 | 75 | -1 | high | same | ready |
| SOCIAL_116 | 116 | 25 | 3 | high | same | ready |
| SOCIAL_99 | 99 | 40 | 2 | high | same | ready |
| SOUND_SONGEND | 110 | 123 | 4 | high | same | ready |
| WINDOW_STATUS | 9 | 69 | 6 | high | same | ready |
| WORLDLIST_FETCH | 108 | 122 | 4 | high | same | ready |

## Totals

* client: needs layout = 41
* client: needs opcode = 1
* client: ready = 33
* server: needs layout = 46
* server: needs opcode = 2
* server: ready = 31

* Packets new in 952 with no 950 counterpart: server 5, client 11.
