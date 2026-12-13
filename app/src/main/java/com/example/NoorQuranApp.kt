package com.example

import android.app.Application
import com.example.audio.AmbientAudioEngine
import com.example.audio.QuranAudioController
import com.example.audio.StoryAudioController
import com.example.audio.VoiceRecorderEngine
import com.example.data.firebase.AuthRepository
import com.example.data.firebase.CloudContentRepository
import com.example.data.firebase.FirebaseClient
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.QuranRepository
import com.example.utils.ConnectivityObserver

class NoorQuranApp : Application() {

  lateinit var database: AppDatabase
    private set

  lateinit var preferencesManager: PreferencesManager
    private set

  lateinit var connectivityObserver: ConnectivityObserver
    private set

  lateinit var quranRepository: QuranRepository
    private set

  lateinit var authRepository: AuthRepository
    private set

  lateinit var cloudRepository: CloudContentRepository
    private set

  lateinit var audioController: QuranAudioController
    private set

  lateinit var storyAudioController: StoryAudioController
    private set

  lateinit var voiceRecorderEngine: VoiceRecorderEngine
    private set

  override fun onCreate() {
    super.onCreate()
    FirebaseClient.ensureInitialized(this)
    database = AppDatabase.getInstance(this)
    preferencesManager = PreferencesManager(this)
    connectivityObserver = ConnectivityObserver(this)
    quranRepository = QuranRepository(this, database.quranDao())
    authRepository = AuthRepository(this)
    cloudRepository = CloudContentRepository(this, preferencesManager)
    val ambientEngine = AmbientAudioEngine(this)
    audioController =
      QuranAudioController(this, quranRepository, cloudRepository, preferencesManager, ambientEngine)
    storyAudioController = StoryAudioController(this, cloudRepository, preferencesManager)
    audioController.onQuranPlaybackStarting = {
      storyAudioController.pauseStoryIfPlaying()
    }
    storyAudioController.onStoryPlaybackStarting = {
      audioController.pauseQuranIfPlaying()
    }
    voiceRecorderEngine =
      VoiceRecorderEngine(this) {
        audioController.pauseQuranIfPlaying()
        storyAudioController.pauseStoryIfPlaying()
      }
  }

  override fun onTerminate() {
    connectivityObserver.unregister()
    audioController.release()
    storyAudioController.release()
    voiceRecorderEngine.release()
    super.onTerminate()
  }
}
