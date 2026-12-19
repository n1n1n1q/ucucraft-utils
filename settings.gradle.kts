rootProject.name = "ucucraft-utils"

// The tab list reads country, rating colour and AFK state through the Countries API (optional at runtime).
if (file("../ucucraft-countries").isDirectory) includeBuild("../ucucraft-countries")
