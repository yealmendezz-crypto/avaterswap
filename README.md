# Avatar Swap (Fabric, Minecraft 26.2) - client-side only
Needs Java 25. Build: `gradle build` -> build/libs/avatarswap-1.0.0.jar (+ Fabric API in mods folder)

RIGHT SHIFT opens the menu (rebind in Options > Controls > Avatar Swap):
  - Left: pick a look (Normal / Random / Alien 1-3 / your own skins) for Everyone,
    or click "Target" to cycle through online players and set one player.
  - Right: pick a Favorite Pickaxe look. Any pickaxe you hold is drawn as that one.
Your own skins: put 64x64 PNGs in .minecraft/config/avatarswap/skins/ then reopen the menu.
Commands still work: /avatar all|set|clear|reset|reload|list
Everything is visual and only you see it.
