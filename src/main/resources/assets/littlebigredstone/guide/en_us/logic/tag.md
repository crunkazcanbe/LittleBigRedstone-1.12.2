@parent logic
@order 12
@icon item:littlebigredstone:tag

# Tag

{logic:tag}

{recipe:littlebigredstone:tag}

Tags send signals without wires, between pieces on the same chip or on chips far apart. An **Emitter** broadcasts while its input is on. A **Sensor** turns on when it hears enough emitters with the same label.

## Settings

- **Mode** - Sensor or Emitter. Starts as Sensor.
- **Label** - the channel name, up to 24 characters: letters, digits, _ and /. Upper and lower case count as different. Starts empty.
- **Threshold (sensor)** - 1 to 100. How many emitters must be on. Starts at 1.
- **Global (sensor)** - Off or On. Starts Off.

## How matching works

A sensor only listens to emitters with exactly the same label. An empty label is a channel too; it matches other empty labels. Every emitter counts once per chip, wherever that chip is, as long as its area is loaded.

With **Global** off, a sensor only hears emitters on chips placed by the same player who placed the sensor's chip, so on a server your channels do not mix with other people's. With **Global** on it hears everyone's.

**Example:** two emitters labelled door and a sensor labelled door with threshold 2: the sensor turns on only while both emitters are on.

## Output strength

Analog: the strongest signal among the emitters it hears.
