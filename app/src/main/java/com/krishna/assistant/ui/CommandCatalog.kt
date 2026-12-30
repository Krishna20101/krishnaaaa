package com.krishna.assistant.ui

/**
 * App ke saare supported commands — Chat ke "Commands" sheet me dikhte hain
 * aur tap karte hi chal jaate hain (bolna zaroori nahi).
 */
data class CommandGroup(val title: String, val items: List<Pair<String, String>>)

object CommandCatalog {

    val groups = listOf(
        CommandGroup(
            "Chat / Type karke kaam",
            listOf(
                "Briefing" to "briefing do",
                "Screen samjho" to "screen samjho",
                "Tum kaun ho?" to "tum kaun ho, apne baare me batao"
            )
        ),
        CommandGroup(
            "Apps",
            listOf(
                "YouTube kholo" to "youtube khol",
                "WhatsApp kholo" to "whatsapp khol",
                "Instagram kholo" to "insta khol",
                "Camera kholo" to "camera khol",
                "Settings kholo" to "settings khol"
            )
        ),
        CommandGroup(
            "Phone control",
            listOf(
                "Torch on / off" to "torch on",
                "Torch band" to "torch band",
                "Volume badhao" to "volume badha",
                "Volume kam" to "volume kam",
                "Mute" to "volume mute",
                "Brightness kam" to "brightness kam",
                "Screenshot" to "screenshot le",
                "Lock karo" to "screen lock kar",
                "Home jao" to "home screen par jao",
                "Peeche jao" to "peeche jao",
                "Recent apps" to "recent apps"
            )
        ),
        CommandGroup(
            "Logon se baat",
            listOf(
                "Call karo" to "call karo 9876543210",
                "WhatsApp message" to "whatsapp par Rahul ko message bhejo ki kal milte hain"
            )
        ),
        CommandGroup(
            "Notifications aur screen",
            listOf(
                "Notification kya aaya" to "notification kya aaya",
                "Screen padho" to "screen par kya likha hai",
                "Button dabao" to "login dabao",
                "Text likho" to "hello likho"
            )
        ),
        CommandGroup(
            "Notes aur reminders",
            listOf(
                "Note likho" to "note likho kal doodh lana hai",
                "Notes dikhao" to "notes dikhao",
                "Note mitao" to "notes mitao",
                "Reminder lagao" to "10 minute baad yaad dilana",
                "Reminders dikhao" to "reminders dikhao",
                "Reminder clear" to "reminder clear karo"
            )
        ),
        CommandGroup(
            "Yaaddasht",
            listOf(
                "Yaad rakho" to "yaad rakho mujhe chai pasand hai",
                "Kya yaad hai" to "kya yaad hai",
                "Bhool jao" to "bhool jao"
            )
        ),
        CommandGroup(
            "Alarm aur info",
            listOf(
                "Alarm" to "7 baje ka alarm lagao",
                "Time" to "time kya hai",
                "Date" to "aaj ki date kya hai",
                "Battery" to "battery kitna hai"
            )
        )
    )

    /** Chat screen ke upar wale quick chips. */
    val quickChips = listOf(
        "briefing do",
        "notes dikhao",
        "torch on",
        "youtube khol",
        "screen samjho",
        "reminders dikhao"
    )
}
