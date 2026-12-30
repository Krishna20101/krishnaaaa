package com.krishna.assistant.actions

/**
 * AI ka plan — natural language command ko ek ya zyada concrete actions me todta hai.
 * Keyword matching ki jagah AI samajhta hai, phir wo actions chalte hain.
 */
data class PlannedAction(
    val action: String,
    val args: Map<String, String> = emptyMap()
) {
    fun arg(key: String): String = args[key]?.trim().orEmpty()
    fun argInt(key: String): Int? = args[key]?.trim()?.toIntOrNull()
    fun argBool(key: String): Boolean =
        args[key]?.trim()?.lowercase() in setOf("true", "1", "yes", "haan", "ha")
}

object ActionSpec {

    /** AI ko diya jaane wala action catalog. Chhota aur strict. */
    const val CATALOG = """
ACTIONS (only these are allowed):
open_app        {"action":"open_app","app":"youtube"}
search_in_app   {"action":"search_in_app","app":"youtube","query":"hello world"}
torch           {"action":"torch","state":"on"|"off"|"toggle"}
volume          {"action":"volume","level":0-100}  OR  {"action":"volume","direction":"up"|"down"}  OR  {"action":"volume","mute":true}
brightness      {"action":"brightness","level":0-100}  OR  {"action":"brightness","direction":"up"|"down"}
call            {"action":"call","target":"Rahul"}   (name or phone number)
whatsapp        {"action":"whatsapp","to":"Rahul","message":"kal milte hain","send":"true"|"false"}
alarm           {"action":"alarm","time":"07:00"}
reminder        {"action":"reminder","text":"paani peena","minutes":10}
note_add        {"action":"note_add","text":"kal doodh lana hai"}
notes_list      {"action":"notes_list"}
notes_clear     {"action":"notes_clear"}
reminders_list  {"action":"reminders_list"}
screenshot      {"action":"screenshot"}
read_screen     {"action":"read_screen"}
briefing        {"action":"briefing"}
battery         {"action":"battery"}
time            {"action":"time"}
date            {"action":"date"}
click           {"action":"click","text":"Login"}
type_text       {"action":"type_text","text":"hello"}
home            {"action":"home"}
back            {"action":"back"}
recents         {"action":"recents"}
lock            {"action":"lock"}
open_settings   {"action":"open_settings","panel":"wifi"|"bluetooth"|"sound"|"display"|"apps"|"accessibility"|"battery"|"location"}
chat            {"action":"chat"}
"""

    const val PLANNER_SYSTEM = """
You are KRISHNA's command planner for an Android phone. Convert the user's Hinglish
command into an ORDERED list of phone actions.

$CATALOG

RULES
1. Reply with ONLY a JSON object: {"actions":[ ... ]} — no markdown, no explanation.
2. "youtube kholo aur usme hello search karo" → open_app youtube, then search_in_app youtube hello.
   Notice: "usme"/"uske andar"/"phir"/"aur" separate the steps. NEVER treat the whole
   sentence as an app name.
3. App names: use the plain popular name (youtube, whatsapp, instagram, chrome, maps, camera).
   Strip filler words like kholo, karo, please, boss.
4. If the user only asks a question / makes conversation (not a phone task) → [{"action":"chat"}].
5. If a detail is missing (e.g. reminder time), use a sensible default:
   reminder = 10 minutes, alarm = next occurrence of that time, whatsapp send = true.
6. Never invent apps or actions outside the catalog.
7. Max 4 actions.

EXAMPLES
"youtube kholo aur usme hello search kro" → {"actions":[{"action":"open_app","app":"youtube"},{"action":"search_in_app","app":"youtube","query":"hello"}]}
"torch on karo" → {"actions":[{"action":"torch","state":"on"}]}
"10 minute baad paani peene ke liye yaad dilana" → {"actions":[{"action":"reminder","text":"paani peena","minutes":10}]}
"rahul ko whatsapp karo ki kal milte hain" → {"actions":[{"action":"whatsapp","to":"Rahul","message":"kal milte hain","send":"true"}]}
"tum kaun ho" → {"actions":[{"action":"chat"}]}
"""

    val ALLOWED: Set<String> = setOf(
        "open_app", "search_in_app", "torch", "volume", "brightness", "call", "whatsapp",
        "alarm", "reminder", "note_add", "notes_list", "notes_clear", "reminders_list",
        "screenshot", "read_screen", "briefing", "battery", "time", "date", "click",
        "type_text", "home", "back", "recents", "lock", "open_settings", "chat"
    )
}
