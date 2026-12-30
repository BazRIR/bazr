package ir.bazr.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubUrlParserTest {
    @Test
    fun parsesShortOwnerRepo() {
        assertEquals("yuliskov/SmartTube", GitHubUrlParser.parseRepo("yuliskov/SmartTube"))
    }

    @Test
    fun parsesFullGitHubUrls() {
        assertEquals(
            "BazRIR/bazr",
            GitHubUrlParser.parseRepo("https://github.com/BazRIR/bazr/releases/latest")
        )
        assertEquals(
            "localsend/localsend",
            GitHubUrlParser.parseRepo("https://github.com/localsend/localsend.git")
        )
    }

    @Test
    fun rejectsInvalidInputs() {
        assertNull(GitHubUrlParser.parseRepo(""))
        assertNull(GitHubUrlParser.parseRepo("https://gitlab.com/user/repo"))
        assertNull(GitHubUrlParser.parseRepo("not-a-repo"))
    }
}
