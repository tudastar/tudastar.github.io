package com.example.tudastar.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tudastar.data.model.Category
import com.example.tudastar.data.model.QuizQuestion
import com.example.tudastar.data.model.withShuffledOptions
import com.example.tudastar.data.repository.TudastarRepository
import com.example.tudastar.logic.exam.ExamEvaluator
import com.example.tudastar.logic.exam.ExamQuestionItem
import com.example.tudastar.logic.progress.LearningRewards
import com.example.tudastar.logic.progress.Reward
import com.example.tudastar.ui.screens.ExamPhase
import com.example.tudastar.ui.screens.ExamSession
import com.example.tudastar.ui.util.SoundManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.tudastar.util.json.JSONArray
import com.example.tudastar.util.json.JSONObject

/** A 4. osztályos próbadolgozat tantárgyai (vegyes dolgozatnál mindhárom). */
private val EXAM_SUBJECTS = listOf(Category.NATURE_SCIENCE, Category.MATH_LOGIC, Category.HUNGARIAN)

/**
 * A próbadolgozat állapota és logikája. A navigációs bejegyzéshez kötött, így kártyamegnyitás és
 * fülváltás után is megmarad; a SavedStateHandle-be mentve a folyamat leállítását is túléli.
 */
class ExamViewModel(
    private val repository: TudastarRepository,
    private val rewards: LearningRewards,
    private val handle: SavedStateHandle
) : ViewModel() {

    val session = ExamSession()
    var configMessage by mutableStateOf<String?>(null)
        private set
    var dueReviewCount by mutableIntStateOf(0)
        private set

    private var timerJob: Job? = null
    private var isVisible = false

    init {
        handle.get<String>(STATE_KEY)?.let { restore(it) }
    }

    fun refreshReviewCount() {
        viewModelScope.launch { dueReviewCount = repository.countDueReview() }
    }

    /** A képernyő látható-e: a stopper csak ilyenkor megy. */
    fun setVisible(visible: Boolean) {
        isVisible = visible
        updateTimer()
    }

    fun selectCategory(category: Category?) {
        session.selectedCategory = category
        persist()
    }

    fun selectQuestionCount(count: Int) {
        session.questionCount = count
        persist()
    }

    fun selectOption(index: Int) {
        session.selectedOption = index
        persist()
    }

    fun startExam() {
        viewModelScope.launch {
            val category = session.selectedCategory
            val subjects = if (category != null) listOf(category) else EXAM_SUBJECTS
            val items = subjects
                .flatMap { repository.getCards(it, curriculumOnly = true) }
                .flatMap { card ->
                    card.quiz.map { q ->
                        ExamQuestionItem(card.id, card.title, card.category, q.withShuffledOptions())
                    }
                }

            if (items.isEmpty()) {
                configMessage = "Ehhez a tantárgyhoz még nincs elérhető tanmenetkártya."
                return@launch
            }
            configMessage = null
            session.questions = items.shuffled().take(session.questionCount)
            session.examCategory = category
            session.currentIndex = 0
            session.selectedOption = null
            session.elapsedSeconds = 0
            session.result = null
            session.reward = null
            session.phase = ExamPhase.RUNNING
            SoundManager.playClick()
            persist()
            updateTimer()
        }
    }

    fun submitAnswer() {
        val selected = session.selectedOption ?: return
        session.questions[session.currentIndex].selectedAnswer = selected

        if (session.currentIndex < session.questions.size - 1) {
            session.currentIndex += 1
            session.selectedOption = null
            SoundManager.playClick()
            persist()
            return
        }

        // Dolgozat vége: kiértékelés, mentés, jutalom
        val result = ExamEvaluator.evaluate(session.questions)
        session.result = result
        session.phase = ExamPhase.RESULT
        updateTimer()
        if (result.schoolGrade >= 4) SoundManager.playFanfare() else SoundManager.playSuccess()
        persist()
        val items = session.questions
        val category = session.examCategory
        val duration = session.elapsedSeconds
        viewModelScope.launch {
            session.reward = rewards.onExamFinished(category, items, result, duration)
            persist()
            refreshReviewCount()
        }
    }

    /** Új dolgozat vagy kilépés: vissza a beállításokhoz. */
    fun reset() {
        session.reset()
        updateTimer()
        persist()
    }

    private fun updateTimer() {
        val shouldRun = isVisible && session.phase == ExamPhase.RUNNING
        if (shouldRun && timerJob?.isActive != true) {
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000)
                    session.elapsedSeconds += 1
                    if (session.elapsedSeconds % 5 == 0) persist()
                }
            }
        } else if (!shouldRun) {
            timerJob?.cancel()
            timerJob = null
        }
    }

    // ---------- Mentés / visszaállítás a SavedStateHandle-be ----------

    private fun persist() {
        val json = JSONObject()
            .put("phase", session.phase.name)
            .put("selectedCategory", session.selectedCategory?.name ?: "")
            .put("questionCount", session.questionCount)
            .put("currentIndex", session.currentIndex)
            .put("selectedOption", session.selectedOption ?: -1)
            .put("elapsed", session.elapsedSeconds)
            .put("examCategory", session.examCategory?.name ?: "")
            .put("questions", JSONArray().apply {
                session.questions.forEach { item ->
                    put(
                        JSONObject()
                            .put("cardId", item.cardId)
                            .put("cardTitle", item.cardTitle)
                            .put("category", item.category.name)
                            .put("id", item.question.id)
                            .put("question", item.question.question)
                            .put("options", JSONArray(item.question.options))
                            .put("answer", item.question.answer)
                            .put("explanation", item.question.explanation)
                            .put("selected", item.selectedAnswer ?: -1)
                    )
                }
            })
        session.reward?.let {
            json.put("reward", JSONObject().put("stars", it.stars).put("xp", it.xp)
                .put("leveledUp", it.leveledUp).put("quest", it.questCompleted))
        }
        handle[STATE_KEY] = json.toString()
    }

    private fun restore(text: String) {
        try {
            val json = JSONObject(text)
            session.selectedCategory = json.optString("selectedCategory").ifBlank { null }?.let { Category.fromString(it) }
            session.questionCount = json.optInt("questionCount", 10)
            session.examCategory = json.optString("examCategory").ifBlank { null }?.let { Category.fromString(it) }
            val arr = json.optJSONArray("questions") ?: JSONArray()
            session.questions = (0 until arr.length()).map { i ->
                val q = arr.getJSONObject(i)
                val opts = q.getJSONArray("options")
                ExamQuestionItem(
                    cardId = q.getString("cardId"),
                    cardTitle = q.getString("cardTitle"),
                    category = Category.fromString(q.getString("category")),
                    question = QuizQuestion(
                        id = q.getString("id"),
                        cardId = q.getString("cardId"),
                        question = q.getString("question"),
                        options = (0 until opts.length()).map { opts.getString(it) },
                        answer = q.getInt("answer"),
                        explanation = q.optString("explanation")
                    ),
                    selectedAnswer = q.optInt("selected", -1).takeIf { it >= 0 }
                )
            }
            session.currentIndex = json.optInt("currentIndex", 0)
            session.selectedOption = json.optInt("selectedOption", -1).takeIf { it >= 0 }
            session.elapsedSeconds = json.optInt("elapsed", 0)
            session.phase = ExamPhase.valueOf(json.optString("phase", ExamPhase.CONFIG.name))
            if (session.phase == ExamPhase.RESULT) session.result = ExamEvaluator.evaluate(session.questions)
            json.optJSONObject("reward")?.let {
                session.reward = Reward(it.getInt("stars"), it.getInt("xp"), it.getBoolean("leveledUp"), it.optBoolean("quest"))
            }
            if (session.phase != ExamPhase.CONFIG && session.questions.isEmpty()) session.reset()
        } catch (_: Exception) {
            session.reset()
        }
    }

    private companion object {
        const val STATE_KEY = "exam_state"
    }
}
