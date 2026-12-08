package mx.virgo.app.ml

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mx.virgo.core.domain.ImageContentChecker

@Module
@InstallIn(SingletonComponent::class)
abstract class MlModule {
    @Binds
    abstract fun bindImageContentChecker(impl: MlKitImageContentChecker): ImageContentChecker
}
