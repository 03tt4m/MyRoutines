package it.matteopinna.myroutines.buildlogic

private const val MAX_MINOR_AND_STAGE = 100
private const val MAX_PATCH = 64
private const val MAX_MAJOR = 213

/**
 * App version parsed from `myroutines.version` (SemVer with optional `-alpha.N`, `-beta.N`, `-rc.N`).
 *
 * Derived numbers must grow monotonically across releases, because Android refuses to install
 * an update with a lower versionCode and the Windows installer uses the numeric version to upgrade.
 */
data class AppVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val stage: Stage,
    val stageNumber: Int,
) {
    enum class Stage(
        val label: String,
        val rank: Int,
    ) {
        ALPHA("alpha", 1),
        BETA("beta", 2),
        RC("rc", 3),
        STABLE("", 9),
    }

    val name: String
        get() =
            buildString {
                append("$major.$minor.$patch")
                if (stage != Stage.STABLE) append("-${stage.label}.$stageNumber")
            }

    /** major*10^7 + minor*10^5 + patch*10^3 + stage*100 + N, e.g. 1.2.3-beta.4 -> 10_203_204. */
    val androidVersionCode: Int
        get() = major * 10_000_000 + minor * 100_000 + patch * 1_000 + stage.rank * 100 + stageNumber

    /** Windows MSI accepts only MAJOR.MINOR.BUILD (255.255.65535), so pre-release info goes into BUILD. */
    val desktopPackageVersion: String
        get() = "$major.$minor.${patch * 1_000 + stage.rank * 100 + stageNumber}"

    companion object {
        private val PATTERN = Regex("""^(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)\.(\d+))?$""")

        fun parse(value: String): AppVersion {
            val match =
                requireNotNull(PATTERN.matchEntire(value.trim())) {
                    "Invalid version '$value'. Expected MAJOR.MINOR.PATCH or MAJOR.MINOR.PATCH-(alpha|beta|rc).N"
                }
            val (major, minor, patch, stageLabel, stageNumber) = match.destructured
            val version =
                AppVersion(
                    major = major.toInt(),
                    minor = minor.toInt(),
                    patch = patch.toInt(),
                    stage = stageOf(stageLabel),
                    stageNumber = stageNumber.ifEmpty { "0" }.toInt(),
                )
            require(
                version.minor < MAX_MINOR_AND_STAGE && version.patch < MAX_PATCH &&
                    version.stageNumber < MAX_MINOR_AND_STAGE,
            ) {
                "Version '$value' exceeds the ranges supported by versionCode/MSI (minor<100, patch<64, N<100)"
            }
            require(version.major <= MAX_MAJOR) { "Major version too large for Android versionCode" }
            return version
        }

        private fun stageOf(label: String): Stage =
            if (label.isEmpty()) Stage.STABLE else Stage.entries.first { it.label == label }
    }
}
