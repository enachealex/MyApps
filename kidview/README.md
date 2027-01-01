# KidView

A YouTube player for kids' Android tablets and phones that parents control, from a dashboard in
any browser or the KidView Parent app. Each family runs the KidView server on a computer in their
own home. Your website only hands out the downloads and announces new versions. It never sees
any family's rules, activity or videos.

```
 Kids' tablets / phones          A computer at each family's home          YouTube
 ┌──────────────────┐  Wi-Fi   ┌──────────────────────────────┐          ┌─────────┐
 │  KidView app     │ ───────▶ │  KidView server              │ ───────▶ │         │
 │                  │ ◀─────── │  applies the rules, streams   │ ◀─────── │         │
 └──────────────────┘          │  video, keeps the library     │          └─────────┘
 ┌──────────────────┐          │  dashboard in the browser     │
 │  KidView Parent  │ ───────▶ │                               │      Your website
 │  (parent phone)  │ ◀─────── └──────────────────────────────┘      ┌──────────────┐
 └──────────────────┘   apps and servers check latest.json ───────▶ │ downloads +  │
                                                                     │ latest.json  │
                                                                     └──────────────┘
```

## What's here

| Folder | What it is |
|---|---|
| `server/` | The server (Python, FastAPI, yt-dlp) and the dashboard (`admin.html`). `kidview_tray.py` is the Windows tray app. |
| `android/` | Both apps (Kotlin, Jetpack Compose): `app` is the kids' app, `parent` is KidView Parent. |
| `windows/` | The Windows installer (`Install KidView.cmd`) and uninstaller. |
| `docker/install.sh` | The Docker installer and updater families run on a home server, NAS or Raspberry Pi. |
| `site/index.html` | The download page and setup guide for families, filled in when you publish. |
| `downloads/` | What families download, published at https://myapps.thejumpvault.com/kidview/ by the MyApps site. Only the release scripts change it. |
| `scripts/` | `release.ps1` and `publish.ps1`, and `site.json` (the downloads address and how to publish). |
| `deploy/` | Notes for your own home server. Private: it's in `.gitignore`. |

## Running it while you work on it

- Server: double-click **Start KidView Server.bat** (Windows), or `python app.py` in `server/`.
  Dashboard at http://localhost:8765/admin.
- Apps: open `android/` in Android Studio, or `gradlew assembleRelease` there.

## Shipping a new version

See [RELEASING.md](RELEASING.md). In short: `.\scripts\release.ps1 1.1.0` builds everything and puts a
draft on your website that nobody is told about. Try it, then `.\scripts\publish.ps1 1.1.0` sends it to
every family, who each choose when to install it.

## What KidView does

- **Watching** on/off, with "allow for 30 minutes / 1 hour / 2 hours / until the schedule ends" during a schedule.
- **Schedules** when watching is off or only allowed, for every device or just some, enforced even offline.
- **Rules**: blocked topics (Roblox, scary games, brainrot memes, pranks), blocked words (tricks like
  "sk1bidi" are caught), **Filtered** (anything not blocked) or **Approved** (only allowed channels and
  Picks), allowed and blocked channels, blocked videos.
- **Personal approvals**. In **Kids → select a device → Restrictions**, turn on **Only videos
  I approve**. Paste reviewed video links into **Approved for**. An empty list allows nothing.
  Family Picks, approved channels and other children's approvals do not carry over.
- **Offline access** defaults to a day after sync. Select online only or a limit of up to
  seven days. Approved videos download on unmetered Wi-Fi. Check **Last policy sync** and
  the device's Offline tab before leaving home. Changes reach disconnected devices on reconnect.
- **Startup** checks for signed updates while loading Home, prefetching thumbnails and
  preparing the first available online lookup. A newer verified version offers Update or Later.
- **Activity** for 7 days by default (older is deleted), filterable by device, type, date and text.
- **Offline library**: channels and videos downloaded by the server and copied to devices on home Wi-Fi
  (the kids' **Offline** tab).
- **Kids' app** has Home, Saved, Offline and Play tabs. Kids save videos with the heart in the player.
  Saved also has their **History**. Anything blocked since it was saved or watched drops out of both.
- **Play** opens *Lantern Bay*. New players start at Cedar Hollow. Pause and choose **Back to
  KidView videos**, or use Android Back, to return to the video library.
  Android's bottom buttons stay hidden across the kids' app. Swipe in from the screen edge
  to show them temporarily.
- **Game controls** need version 1.8.1 or later on the home server and each child's device.
  Open **Watching** in KidView Parent or **Home** in the browser dashboard to pause all games.
  Choose **Kids → device → Game** for an individual pause, daily minutes, extra time today,
  daily play hours, multiplayer and offline solo play. Pausing games leaves videos available.
  The existing Watching switch and schedules still apply to both.
  - The server uses its local clock and resets the allowance and bonus at midnight.
    Time counts while Play is in front, including its menus. The server grants up to six
    seconds at a time. Closing the app may count those last few seconds.
  - Connected devices stop within seconds. Offline devices receive changes on reconnect.
    Solo play can continue under an existing offline grant until it expires. A daily limit,
    restricted play hours or turning off offline solo play requires a live connection after sync.
    Usage reflects connected game time only. Older kids' apps cannot enforce the new solo limits.
- **Explore from home** by holding a drag to steer, or tap a green sign to follow
  the road. Drag again at any time to take over. Use **Call car** for a longer trip
  and **Park** to get out. Tap a parked car to climb back in.
  - From Cedar Hollow, go west for Otter Island, north for Cloud Pass or south
    across the wooden bridge for town. Head east through Old Mill and Honeyfield
    to reach the Wilds. The northbound roads from Bloom Hill and Kite Ridge
    also lead into the Wilds.
  - Park to walk through doors, enter Echo Cavern, explore the drains or dive
    at Otter Island. At Harbor, walk onto Lantern Quay and follow the **Pebble
    Pier** sign to the ferry. Follow **Quay** for the return trip.
- **Backpack** opens when you tap the orange bag by the coin count or on Moss's back.
  Pull an item out of its labeled pocket. Tap the orange bag to switch items, or touch
  the ground outside the item to put it down and walk away.
  - **Map** unfolds to show the trails, West Bay, East Bay and the Wilds. Swipe the paper or tap
    a tab to change regions. Drag the red pin onto a destination, or tap its picture.
    Gold marks your location. The bottom of each town sheet has five shortcuts.
  - **Journal** opens where you left your bookmark. Swipe either way or tap a corner
    to flip pages. Follow a story clue, visit a picnic pal, check on a project or
    see the fish, finds, medals and friendship stickers you've collected.
  - **Phone** holds the town directory. Tap a neighbor to visit them, or call once
    you've become friends. This toy phone only reaches characters inside the game.
- **The Wilds** span 64 connected outdoor areas in eight regions. Each area is as
  large as Cedar Hollow. Tap the **Town** sign at any crossroads to follow the
  winding roads back to Bloom Hill. For a shortcut, pull out the map and tap
  **Wilds**. Choose a region and drop the pin on a landmark. For distant stops
  the shuttle leaves you on the path.
  - Follow the dirt roads on foot or ride a trail bike after passing the driving test.
    The world scrolls continuously across the region boundaries. Take a friend or pet along.
  - Tap the gold star or **Trail** to approach a landmark. Spin a mill, follow a
    bird through a lens, mend a jetty or try one of the other tasks. Each stamp pays
    once. Finishing a region earns extra coins. Revisit a flag for food and fuel.
  - Flip to the last journal spread to see your passport. Dots show places visited
    and stars show activities completed. Tap a region to open its map. Tapping
    **Wilds** again returns to the eight-region overview.
- **Cedar Hollow and the trails** share your coins, pets, food, day and clothing with town.
  Tap the picnic basket, open the orange backpack and drag the snack onto Moss.
  Try the coat rack or stop in the fern bush to
  avoid the ranger. Follow **Clue** through four short chapters and vote at town hall.
  Open the journal for trail clues or pause to see **Jobs** and **Town**.
  - Touch a gold badge by a work site in Old Mill or on Otter Island. You can also
    pick a uniform in **Jobs** to follow the trails to work. Work takes place on the map.
    Connect the fire hose, turn the valve and sweep the stream across the flames. At the
    port, hold the hook over a crate, lift it over the wall and lower it onto the ship.
    Other shifts let you manage a crossing, run the clinic, wheel a hiker to the ambulance,
    order and build a park, deliver packages or photograph birds. Follow the arrows
    through Old Mill to drive the delivery van from the garage to the loft. For the park
    and photo jobs, follow **Work** between sites. Touch empty ground to walk away.
    **Step out** releases the tool. **Work** guides you back. A saved shift keeps
    completed steps. A partially completed step restarts after closing the app.
  - Follow the gold star to work on a clue. Sweep the brush across the stump,
    trace the lock on the chest and pull the bell up from the reef. At the last
    stop, drag the ballot to choose free camping or free fuel.
  - Try the road test, swap rides at the garage,
    refill the tank or paint your ride. The trail license covers the motorcycle, shuttle
    and tractor. The original town cars still work without a license.
  - Drag farther to run. Use the footbridge to cross the creek quickly. Look for deer,
    rabbits and butterflies. Quiet walking lets you get closer. Rain comes every fourth
    day in warm inland areas, starting on day three.
  - Drag toward the flag to set golf shot direction and strength. Release to putt.
    Lead moving snowmen with a throw. Hold and steer for the road test and motocross.
    Swipe to push off on skates and compensate for moving water when surfing.
  - Buy a campsite or pie stand. Drag coins from your wallet to the green tray.
    The last drop pays for the purchase. Walk away before then to keep your money.
    Bring berries to the stand and advertise before selling.
    Collect seeds, plant and water a crop in Honeyfield, then sleep or use a tractor
    before harvesting. In Old Mill, rent the loft for a bed, TV and computer.
  - The season changes every three days. Tap Holiday square in Old Mill to change it
    early. Look for Halloween treats at Honeyfield and winter presents at Cloud Pass.
    The island has surfing, waterskiing and a dive to Glass Reef. Watch for jellyfish.
  - Open **Pause → Wardrobe** to try on hats, tops, bottoms, shoes, glasses,
    scarves, bags and uniforms. Use the arrows or **Mix it up**, then tap **Wear it**
    to keep the outfit. **Cancel** leaves the current outfit alone.
  - **Play together** starts off each time you open Play. Turn it on in **Pause** on
    each device paired to the same KidView server (1.8.0 or later). Meet in town,
    on the trails, inside buildings or at the pier. Tap **Wave** to say hello.
    Each player keeps their own story, clock, belongings and progress.
  - For a shared game, choose **Join Firefly Relay** on two or more devices.
    Everyone meets in Cedar Hollow. Run to the light or tap its marker, then let
    a teammate catch the next one. Catch six together to finish a round.
  - The server checks pairing and play time and assigns temporary animal nicknames.
    There is no public lobby or chat. The server holds game positions, outfits,
    movement, waves and relay state in memory. Players drop out after four seconds
    without contact. Stale players are cleared on the next request. Solo play
    works without connecting to the game service.
- **Lantern Bay town** has fifteen districts. Play as Moss the sasquatch or switch to
  Pip the crab from the pause menu. Tap to walk, tap a car to drive and drag to steer.
  Pick a destination on the **Map** to travel there automatically. Touch the activity name
  on a West Bay district sign to start work there. **Go** guides you to a stop.
  For a rally, steer through each flag yourself. For a delivery, drag a parcel into
  the box. Keep the lens on a bird to take a passenger's photo and follow a firefly
  with your light to bring it along. Drag the gold star to the posts in order at Star Hill.
  Deliver mail, guide fireflies, take visitors on tours, race, ski, fish, pick apples or memorize
  stars. Find a lantern in each district to light up the cabin. Catch the ferry at Harbor
  for the original Pebble Pier movie quest, pearls and turtle.
- **Open Streets** connects West Bay and East Bay by road. Cars and buses wait at signals
  and slow down for walkers. Each district has a resident who travels to work, takes a lunch
  break and goes home at night. Tap a neighbor to talk. Walk up to a doorway arrow or tap
  the building to go inside. Walk to the exit mat to return to the street.
  - Try the watering can beside Cedar Cabin on the dry planter across the road. Open
    **Map** and pick **East Bay** to find six more jobs. Pick up a tool at the left counter
    inside a workshop and approach three glowing work sites. Follow the floating tool
    to sweep water over the dirt, dig, focus a camera, catch moths, turn a wrench
    or lift a lantern. Touch away from the site to stop working.
  - Water flower beds on Bloom Hill, photograph hares on Kite Ridge, fix clocks in Clock
    Square, survey moths in Mothwood, dig for bells at the Shipyard or light the lamps on
    Beacon Beach. Jobs refresh in the morning. Tap **Tools** or the wrench on the pack.
    Drag a tool to your character to hold it or put it away. Drag a held tool to the
    ground to set it down. Drag any tool to the compass to find it or its next job.
  - Watch birds patrol Kite Ridge, Mothwood and the Shipyard. Hide in bushes, tap **Sneak**
    and stand still, or tap **Toss** and aim a pine cone to draw the birds away.
    If they spot you, you return to cover and keep your finds.
- **Town** opens the daily events board, quest log and neighborhood directory.
  - Check **Today** in the morning, around lunch and after sunset. Tap **Visit** to join a
    duck parade, pop bubbles, chase a kite, find the hidden crab, catch stars or launch lanterns.
    Each event stays available until the next in-game day. Win coins and collect all six stamps.
  - Open **People** to find a resident where they are right now. Talk on the street or at
    work. They remember visits, favorite foods, local jobs and events. They can also notice
    your pet, quiet steps or fast driving. Visit on different days and help out to earn hearts.
    Best friends offer a berry tart each day.
  - A gold **!** marks a new request and a green check marks a handoff or reward. Each of the
    15 residents has two connected quests. Return a missing item, meet another neighbor and
    help with a local activity. Finish both to hang a friendship flag at their building.
    Use **Quests** to find the next person or object. Accepted quests stay open across days.
  - Tap a neighbor. They'll stop to talk while the rest of town keeps moving. Choose
    a reply below their speech bubble, ask a question, suggest a new landmark or propose
    a party. Ask **Can I help?** for a favor. Open the pack during a conversation and
    drag a favorite snack to the speaker to give a gift. Tap **Bye!** or walk away to leave.
  - Choose **Just you and me!** for two friendship hearts with that neighbor. Invite a friend
    instead to earn one heart with each as you visit the friend and pick a color together.
    Each neighbor can have up to five hearts.
  - Follow **Town → Quests** to gather wood and paint or play the party game. Return to the
    host for 25 coins and choose who to thank on the ribbon. Naming a neighbor gives them
    another heart. Look for the new decorations outside the host’s building.
  - Each neighbor can work on one plan at a time. Visit on a later day to try the other
    idea. After both plans, you can change the sign’s color once a day.
- **Calling friends** unlocks at three hearts. Pull out the phone, swipe through contacts
  and tap a friend's name. Wait for them to answer, suggest a plan and tap **Let’s go!**
  When the phone rings, answer to hear the invitation. Put it away to decide later that
  day, or decline without losing hearts.
  - **Come over** takes you to Cedar Cabin. In Snack Pairs, drag a bottom card onto
    your friend's gold card. Match all three for their favorite snack.
  - **Go for a drive** puts your friend in the passenger seat. Steer until the progress
    meter fills. Parking pauses the ride.
  - **Go fishing** takes you to Lily Lake. Drag the float over the fish and hold to hook
    it. Follow the fish and lift your finger when the line tension turns red. Your friend
    takes the middle turn.
  - **Go camping** takes you to Whisper Camp. Pitch the tent together and your friend
    brings the first log. Light the fire, then toast marshmallows or sleep in the tent.
  - Ask **Hang out?** while talking to invite a friend in person.
    Pull out the phone during an outing to continue, switch activities or say
    goodbye. Friends stay with you until you say goodbye, even after you save. They
    wait at the harbor during a trip to Pebble Pier. Each friend remembers your last
    adventure and earns up to one extra friendship heart a day from outings.
- **Cooking** works at home and in the café. Slide a dish up to the pan. Drag bread
  and a topping into the pan, stir in a circle, swipe up to flip and move the finished
  meal onto the plate. Ingredients stay in the bag until you finish.
- **The Night Market** is an eight-chapter story in Lantern Bay. Turn to the second journal spread or
  visit June inside Cedar Cabin to begin. Gold signs point to the next activity. Tap an object
  to walk over and use it. The bottom row on the town map has shortcuts to the story locations.
  - Drag food into the basket at Clover Market. At checkout, slide each item onto
    the scanner or up into **Return**. Drag coins into **Pay** to settle the bill.
    Leaving halfway keeps both your coins and the unpurchased groceries in the basket.
    Talk to Kit and drag requested items onto the shelf to earn coins.
  - At Honeybee Café or Sunset Grill, slide a dish up to the bell to order it and
    pay at the till. Deliver a cooked meal from your pack to Bo or pack a hiker’s lunch.
    Tap a walking neighbor to share a picnic.
  - Visit June to upgrade the cabin. Try on hats, harvest greenhouse berries and take a pet
    along. Tap the pack on Moss’s back or the orange pack by the coin count.
    Drag a snack to your pet or eat it yourself for extra energy. Pull out the ball
    to play fetch in town or indoors.
  - Pitch a tent at Whisper Camp. Hold still when the owl watches, collect three logs and
    light the fire. Sleep here or at home to start a new day and refresh the picnic requests.
  - Sail from Lantern Quay, collect three floating lights and return them to the jetty.
    Drag to steer or use **Pilot** for one leg. Lift each lantern into the boat when
    you come to a stop. **Moor** keeps recovered lights aboard.
- **Game saves** preserve existing beach and mainland progress across updates. Progress stays on the
  device until you pair it again. Watching schedules, the Watching switch and each device's
  offline allowance also apply to Play. The game needs no video downloads.
- **Playback queue**. Tap the picture to show Previous, Next and your position in the list.
  When a video finishes, **More to watch** slides up. Swipe sideways and tap a thumbnail to play it.
- **Autoplay** starts off. Switch it on under **Home → Watching** on the dashboard or
  **Settings → Kids' app** in KidView Parent. Override it for one device in **Kids → Restrictions**.
  The five-second countdown offers **Play now** and **Stop autoplay**. Picking a thumbnail cancels
  the countdown. Autoplay stops at the end of the queue.
- **Parent accounts** with PINs, and a log of who changed what.
- **Setup by QR code**, live refresh when rules change, and update prompts that the parent accepts.
- **On iPhone**, the dashboard installs as an app from Safari (Add to Home Screen), with tabs along the
  bottom like the Android parent app. It's served by each family's own server, so it updates with it.

## Good to know

- Update the server first, then both apps. Create a parent account and leave local sign-in enabled.
  Pairing codes work once and expire in ten minutes. Manage active sign-ins under **Security**.
- [Set up HTTPS and review offline behavior](AUDIT.md). Until configured, the server uses
  unencrypted HTTP on the home network. Keep it private.
- KidView uses [yt-dlp](https://github.com/yt-dlp/yt-dlp) for personal, at-home use.
  Its version is pinned in the server requirements. Test changes to the pin before publishing.
- Protect the signing key in android/signing and keep a secure backup. See [RELEASING.md](RELEASING.md).
