package de.wikaar.wikarradio

import de.wikaar.wikarradio.data.AppVersion
import de.wikaar.wikarradio.data.ReleaseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppReleaseTest {
    @Test fun `version comparison`() {
        assertTrue(AppVersion.isNewer("v1.6.0", "1.5.7"))
        assertTrue(AppVersion.isNewer("1.5.10", "1.5.9"))
        assertTrue(AppVersion.isNewer("2", "1.9.9"))
        assertFalse(AppVersion.isNewer("v1.5.7", "1.5.7"))
        assertFalse(AppVersion.isNewer("1.5", "1.5.0"))
        assertFalse(AppVersion.isNewer("1.4.9", "1.5.0"))
        assertFalse(AppVersion.isNewer("", "1.0"))
        assertTrue(AppVersion.isNewer("1.6.0-beta", "1.5.7"))
    }

    private val release = """{"tag_name":"v1.6.0","html_url":"https://github.com/Wikaar/W-Radio/releases/tag/v1.6.0",
        "draft":false,"prerelease":false,"body":"## W Radio 1.6.0\n\n- **Автообновление**\n\n### EN\n- Self-update",
        "assets":[{"name":"notes.txt","size":3,"browser_download_url":"https://x/notes.txt"},
                  {"name":"WRadio-1.6.0.apk","size":16503700,"browser_download_url":"https://github.com/Wikaar/W-Radio/releases/download/v1.6.0/WRadio-1.6.0.apk"}]}"""

    @Test fun `parses release with apk asset`() {
        val info = ReleaseParser.parse(release)!!
        assertEquals("1.6.0", info.version)
        assertEquals("v1.6.0", info.tag)
        assertEquals(16503700L, info.apkSize)
        assertTrue(info.apkUrl.endsWith("WRadio-1.6.0.apk"))
    }

    @Test fun `release without apk or draft is ignored`() {
        assertNull(ReleaseParser.parse("""{"tag_name":"v2","assets":[{"name":"a.zip","browser_download_url":"https://x/a.zip"}]}"""))
        assertNull(ReleaseParser.parse("""{"tag_name":"v2","draft":true,"assets":[{"name":"a.apk","browser_download_url":"https://x/a.apk"}]}"""))
        assertNull(ReleaseParser.parse("""{"tag_name":"v2","assets":[{"name":"a.apk","browser_download_url":"http://x/a.apk"}]}"""))
    }

    @Test fun `notes pick language section`() {
        val body = ReleaseParser.parse(release)!!.notes
        assertEquals("• Автообновление", ReleaseParser.notesFor(body, "ru"))
        assertEquals("• Self-update", ReleaseParser.notesFor(body, "en"))
        assertEquals("• Self-update", ReleaseParser.notesFor(body, "de"))
        assertEquals("• one", ReleaseParser.notesFor("- one", "de"))
    }
}
