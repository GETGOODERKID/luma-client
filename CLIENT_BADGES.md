# Veyra player-list badge

Veyra permanently adds a small aqua diamond after the local player's overhead nameplate and in Minecraft's vanilla multiplayer player list (opened with the player-list key, usually Tab). The badge is built in and has no toggle.

This version marks only the player running Veyra. A normal Minecraft client does not receive other players' client-brand strings: the vanilla client-brand message is sent from a client to the server, not broadcast to every other player. A client-only mod therefore cannot reliably identify all Veyra users on an arbitrary server.

Showing badges for other Veyra users requires an explicit server-side plugin/mod or another server-supported relay that shares verified client-brand information. Veyra does not send extra custom packets to servers or guess based on usernames.
