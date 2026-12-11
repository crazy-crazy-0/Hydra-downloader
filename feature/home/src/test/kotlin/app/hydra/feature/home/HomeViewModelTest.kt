package app.hydra.feature.home

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import app.hydra.core.domain.repository.SettingsRepository
import app.hydra.core.domain.usecase.ObserveQueueUseCase
import app.hydra.core.domain.usecase.ObserveSettingsUseCase
import app.hydra.core.domain.usecase.ResolveUseCase
import app.hydra.core.model.HydraError
import app.hydra.core.model.HydraResult
import app.hydra.core.model.HydraSettings
import app.hydra.core.testing.FakeJobRepository
import app.hydra.core.testing.FakeMediaRepository
import app.hydra.core.testing.FakeSettingsRepository
import app.hydra.core.testing.MainDispatcherRule
import app.hydra.core.testing.TestData
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModel(
        media: FakeMediaRepository = FakeMediaRepository(),
        settings: SettingsRepository = FakeSettingsRepository(),
    ): HomeViewModel {
        val jobs = FakeJobRepository()
        return HomeViewModel(
            resolveUseCase = ResolveUseCase(media),
            observeQueue = ObserveQueueUseCase(jobs),
            observeSettings = ObserveSettingsUseCase(settings),
            savedStateHandle = SavedStateHandle(),
        )
    }

    @Test
    fun `invalid input disables analyze and shows an inline error`() =
        runTest {
            val vm = viewModel()
            vm.onEvent(HomeEvent.InputChanged("not a link"))
            assertThat(vm.state.value.urlValid).isFalse()

            vm.onEvent(HomeEvent.Analyze)
            advanceUntilIdle()
            assertThat(vm.state.value.error).isNotNull()
        }

    @Test
    fun `valid url resolves and navigates to preview`() =
        runTest {
            val media = FakeMediaRepository(HydraResult.Success(TestData.media()))
            val vm = viewModel(media)
            vm.effects.test {
                vm.onEvent(HomeEvent.InputChanged(TestData.URL))
                vm.onEvent(HomeEvent.Analyze)
                advanceUntilIdle()
                assertThat(awaitItem()).isEqualTo(HomeEffect.NavigateToPreview(TestData.URL))
                cancelAndIgnoreRemainingEvents()
            }
            assertThat(media.resolveCalls).isEqualTo(1)
        }

    @Test
    fun `resolve failure surfaces the error`() =
        runTest {
            val failure = HydraResult.Failure(HydraError.network("offline"))
            val vm = viewModel(FakeMediaRepository(failure))
            vm.effects.test {
                vm.onEvent(HomeEvent.InputChanged(TestData.URL))
                vm.onEvent(HomeEvent.Analyze)
                advanceUntilIdle()
                val effect = awaitItem()
                assertThat(effect).isInstanceOf(HomeEffect.ShowError::class.java)
                cancelAndIgnoreRemainingEvents()
            }
            assertThat(vm.state.value.isResolving).isFalse()
        }

    @Test
    fun `input survives process death through saved state`() =
        runTest {
            val handle = SavedStateHandle()
            val jobs = FakeJobRepository()
            val vm =
                HomeViewModel(
                    resolveUseCase = ResolveUseCase(FakeMediaRepository()),
                    observeQueue = ObserveQueueUseCase(jobs),
                    observeSettings = ObserveSettingsUseCase(FakeSettingsRepository()),
                    savedStateHandle = handle,
                )
            vm.onEvent(HomeEvent.InputChanged(TestData.URL))
            assertThat(handle.get<String>("home_input")).isEqualTo(TestData.URL)
        }

    @Test
    fun `settings drive the selected preset`() =
        runTest {
            val settings = FakeSettingsRepository(HydraSettings(demoMode = false))
            val vm = viewModel(settings = settings)
            advanceUntilIdle()
            assertThat(vm.state.value.selectedPreset).isEqualTo(HydraSettings().defaultPreset)
        }
}
