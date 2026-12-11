package app.hydra

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/**
 * Architecture rules from §18, enforced instead of documented.
 *
 * These run as a unit test in `:app`, which can see every module's sources through the build.
 */
class ArchitectureTest {
    @Test
    fun `domain has no android imports`() {
        Konsist
            .scopeFromModule("core/domain")
            .files
            .assertTrue { file -> file.imports.none { it.name.startsWith("android.") } }
    }

    @Test
    fun `only the python engine references chaquopy`() {
        Konsist
            .scopeFromProject()
            .files
            .filterNot { it.path.contains("engine/python") }
            .assertTrue { file -> file.imports.none { it.name.startsWith("com.chaquo.python") } }
    }

    @Test
    fun `view models are hilt view models`() {
        Konsist
            .scopeFromProject()
            .classes()
            .withNameEndingWith("ViewModel")
            .filterNot { it.name == "MviViewModel" }
            .assertTrue { it.hasAnnotationOf<dagger.hilt.android.lifecycle.HiltViewModel>() }
    }
}
