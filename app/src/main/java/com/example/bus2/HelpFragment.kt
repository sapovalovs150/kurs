package com.example.bus2

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class HelpFragment : Fragment() {

    private lateinit var btnContactSupport: Button
    private lateinit var btnEmailSupport: Button
    private lateinit var btnPartners: Button

    private lateinit var faqHeader: LinearLayout
    private lateinit var faqContent: LinearLayout
    private lateinit var tvFaqArrow: TextView
    private lateinit var rvFaq: RecyclerView

    private var isFaqExpanded = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_help, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeViews(view)
        setupClickListeners()
        setupRecyclerViews()
    }

    private fun initializeViews(view: View) {
        // Быстрые действия
        btnContactSupport = view.findViewById(R.id.btnContactSupport)
        btnEmailSupport = view.findViewById(R.id.btnEmailSupport)
        btnPartners = view.findViewById(R.id.btnPartners)

        // FAQ
        faqHeader = view.findViewById(R.id.faqHeader)
        faqContent = view.findViewById(R.id.faqContent)
        tvFaqArrow = view.findViewById(R.id.tvFaqArrow)
        rvFaq = view.findViewById(R.id.rvFaq)
    }

    private fun setupClickListeners() {
        // Быстрые действия
        btnContactSupport.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+78001234567"))
            startActivity(intent)
        }

        btnEmailSupport.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:support@eventtickets.com")
                putExtra(Intent.EXTRA_SUBJECT, "Помощь с приложением Event Tickets")
            }
            startActivity(intent)
        }

        btnPartners.setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://eventtickets.com/partners"))
            startActivity(intent)
        }

        // Скрываемые секции
        faqHeader.setOnClickListener {
            toggleFaqSection()
        }
    }

    private fun toggleFaqSection() {
        isFaqExpanded = !isFaqExpanded
        if (isFaqExpanded) {
            faqContent.visibility = View.VISIBLE
            tvFaqArrow.text = "▲"
        } else {
            faqContent.visibility = View.GONE
            tvFaqArrow.text = "▼"
        }
    }

    private fun setupRecyclerViews() {
        // FAQ (самые популярные вопросы)
        rvFaq.layoutManager = LinearLayoutManager(requireContext())
        val faqQuestions = listOf(
            Question("Как вернуть билет?", "Возврат билетов возможен не позднее чем за 24 часа до мероприятия. Для возврата перейдите в раздел 'Мои билеты', выберите нужный билет и нажмите 'Вернуть'."),
            Question("Что делать если приложение зависло?", "Попробуйте перезапустить приложение. Если проблема persists, очистите кэш приложения в настройках устройства."),
            Question("Как связаться с поддержкой?", "Шаповалов Сергей. Поставьте 5. Я старался."),
            Question("Можно ли изменить дату мероприятия?", "Изменение даты возможно только если это предусмотрено организатором. Свяжитесь с поддержкой для уточнения."),
            Question("Как работает система бонусов?", "Шаповалов Сергей. Поставьте 5. Я старался.")
        )
        rvFaq.adapter = HelpAdapter(faqQuestions)
    }
}

// Класс для хранения вопроса и ответа
data class Question(val title: String, val answer: String)

// Адаптер для списка вопросов
class HelpAdapter(private val questions: List<Question>) :
    RecyclerView.Adapter<HelpAdapter.QuestionViewHolder>() {

    class QuestionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val questionTitle: TextView = itemView.findViewById(R.id.tvQuestionTitle)
        val answerText: TextView = itemView.findViewById(R.id.tvAnswer)
        val questionArrow: TextView = itemView.findViewById(R.id.tvQuestionArrow)
        val contactButton: Button = itemView.findViewById(R.id.btnContact)
        val divider: View = itemView.findViewById(R.id.divider)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QuestionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_help_question, parent, false)
        return QuestionViewHolder(view)
    }

    override fun onBindViewHolder(holder: QuestionViewHolder, position: Int) {
        val question = questions[position]
        holder.questionTitle.text = question.title
        holder.answerText.text = question.answer
        holder.answerText.visibility = View.GONE
        holder.contactButton.visibility = View.GONE
        holder.divider.visibility = View.GONE

        // Раскрытие/скрытие ответа при клике на вопрос
        holder.itemView.setOnClickListener {
            val isExpanded = holder.answerText.visibility == View.VISIBLE
            holder.answerText.visibility = if (isExpanded) View.GONE else View.VISIBLE
            holder.contactButton.visibility = if (isExpanded) View.GONE else View.VISIBLE
            holder.divider.visibility = if (isExpanded) View.GONE else View.VISIBLE
            holder.questionArrow.text = if (isExpanded) "▶️" else "🔽"
        }

        // Кнопка "Обратиться к специалисту"
        holder.contactButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+78001234567"))
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = questions.size
}