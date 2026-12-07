package com.example.healthmate.data

/**
 * Hướng dẫn chi tiết cho từng bài tập: cách tập, lợi ích cho tim và lưu ý an toàn.
 * Khóa là id trong [ExerciseRepository].
 */
data class ExerciseGuide(
    val summary: String,
    val warmUp: String,
    val steps: List<String>,
    val heartBenefit: String,
    val safety: List<String>
)

object ExerciseGuides {

    private const val DEFAULT_WARMUP = "5 phút đi bộ tại chỗ, xoay khớp cổ, vai, hông, gối và cổ chân."

    private val guides = mapOf(
        "yoga" to ExerciseGuide(
            summary = "Chuỗi tư thế nhẹ nhàng kết hợp hít thở sâu, giúp thư giãn và hạ huyết áp.",
            warmUp = "3 phút ngồi thở bụng chậm: hít vào 4 nhịp, thở ra 6 nhịp.",
            steps = listOf(
                "Tư thế núi: đứng thẳng, hai chân rộng bằng hông, thả lỏng vai — 1 phút.",
                "Tư thế mèo – bò: quỳ bốn điểm, cong rồi võng lưng theo nhịp thở — 10 lần.",
                "Tư thế chó úp mặt: hông đẩy cao, gót chân hướng xuống sàn — giữ 5 nhịp thở.",
                "Tư thế chiến binh II mỗi bên 30 giây, giữ hơi thở đều.",
                "Tư thế em bé để nghỉ 1 phút, rồi lặp lại chuỗi 3–4 vòng.",
                "Kết thúc bằng tư thế xác chết (nằm thả lỏng) 5 phút."
            ),
            heartBenefit = "Hít thở chậm kích hoạt thần kinh phó giao cảm, giảm nhịp tim và huyết áp, giảm căng thẳng.",
            safety = listOf(
                "Người tăng huyết áp tránh các tư thế đầu thấp hơn tim lâu (trồng chuối, cây nến).",
                "Không nín thở; dừng lại nếu chóng mặt."
            )
        ),
        "stretch" to ExerciseGuide(
            summary = "Kéo giãn toàn thân nhẹ nhàng, phù hợp mọi lứa tuổi và cuối mỗi buổi tập.",
            warmUp = "2 phút đi bộ tại chỗ cho cơ ấm lên.",
            steps = listOf(
                "Nghiêng cổ sang trái, phải, mỗi bên giữ 15 giây.",
                "Đan tay vươn cao qua đầu, nghiêng người hai bên — 20 giây mỗi bên.",
                "Kéo giãn cơ đùi trước: đứng một chân, kéo gót chân về mông — 20 giây mỗi chân.",
                "Gập người với tay xuống mũi chân (không nhún) — 20 giây.",
                "Kéo giãn bắp chân: chống tay vào tường, một chân lùi sau — 20 giây mỗi bên.",
                "Lặp lại toàn bộ 2 vòng."
            ),
            heartBenefit = "Cải thiện độ đàn hồi mạch máu và lưu thông máu; giúp nhịp tim hồi phục sau khi tập.",
            safety = listOf("Kéo tới khi căng nhẹ, không đau.", "Thở đều trong lúc giữ tư thế.")
        ),
        "walking_meditation" to ExerciseGuide(
            summary = "Đi bộ chậm, tập trung vào hơi thở và từng bước chân.",
            warmUp = "Đứng yên 1 phút, hít thở sâu và thả lỏng vai.",
            steps = listOf(
                "Đi chậm, mỗi bước khoảng 1 giây, chú ý cảm giác bàn chân chạm đất.",
                "Phối hợp hơi thở: hít vào 2 bước, thở ra 2–3 bước.",
                "Giữ lưng thẳng, mắt nhìn phía trước 2–3 m.",
                "Sau 10 phút, tăng nhẹ tốc độ trong 5 phút, rồi chậm lại 5 phút cuối."
            ),
            heartBenefit = "Giảm hormone căng thẳng (cortisol) — một yếu tố làm tăng huyết áp.",
            safety = listOf("Chọn mặt đường bằng phẳng, đủ ánh sáng.")
        ),
        "light_cycling" to ExerciseGuide(
            summary = "Đạp xe tốc độ nhẹ trên đường bằng hoặc xe đạp tại chỗ.",
            warmUp = "3 phút đạp thật chậm, không tải.",
            steps = listOf(
                "Chỉnh yên sao cho gối hơi cong khi bàn đạp ở điểm thấp nhất.",
                "Đạp đều 60–70 vòng/phút với lực nhẹ, vẫn nói chuyện được.",
                "Giữ nhịp tim trong vùng mục tiêu; giảm tải nếu thở dốc.",
                "3 phút cuối đạp chậm dần để thả lỏng."
            ),
            heartBenefit = "Bài aerobic ít tác động lên khớp, tăng sức bền tim phổi, giúp hạ huyết áp tâm thu.",
            safety = listOf("Đội mũ bảo hiểm khi đạp ngoài đường.", "Uống nước trước và sau khi đạp.")
        ),
        "cardio" to ExerciseGuide(
            summary = "Chuỗi động tác aerobic liên tục: chạy bộ tại chỗ, bước bục, đá gối.",
            warmUp = DEFAULT_WARMUP,
            steps = listOf(
                "Chạy bộ tại chỗ 2 phút.",
                "Bước lên xuống bậc thang / bục thấp 2 phút.",
                "Đá gối cao luân phiên 1 phút.",
                "Đi bộ tại chỗ 1 phút để điều hòa nhịp thở.",
                "Lặp lại 4–5 vòng, giữ nhịp tim trong vùng mục tiêu."
            ),
            heartBenefit = "Tăng thể tích nhát bóp của tim, cải thiện HDL (mỡ tốt), giảm huyết áp khi tập đều.",
            safety = listOf(
                "Nếu đau ngực, tức ngực hoặc khó thở bất thường — dừng ngay.",
                "Thả lỏng 5 phút, không dừng đột ngột."
            )
        ),
        "pilates" to ExerciseGuide(
            summary = "Các bài siết cơ lõi trên thảm, kiểm soát hơi thở và tư thế.",
            warmUp = "3 phút thở sườn và xoay khớp vai, hông.",
            steps = listOf(
                "Hundred: nằm ngửa, nâng nhẹ đầu, vỗ tay theo nhịp thở — 50 lần.",
                "Cuộn người lên chậm (roll up) — 8 lần.",
                "Nâng chân một bên khi nằm nghiêng — 10 lần mỗi bên.",
                "Cầu mông (bridge) — giữ 3 giây, 12 lần.",
                "Plank trên gối 20 giây, lặp 3 lần."
            ),
            heartBenefit = "Cải thiện tư thế và hô hấp, hỗ trợ kiểm soát cân nặng — giảm gánh nặng cho tim.",
            safety = listOf("Thở ra khi gắng sức, tuyệt đối không nín thở.", "Bỏ qua động tác gây đau lưng.")
        ),
        "dance_fitness" to ExerciseGuide(
            summary = "Nhảy theo nhạc với các bước đơn giản, vui và dễ duy trì.",
            warmUp = "3 phút lắc lư, bước sang ngang theo nhạc chậm.",
            steps = listOf(
                "Bước chạm sang ngang kết hợp vung tay — 2 phút.",
                "Grapevine (bước chéo) sang trái phải — 2 phút.",
                "Đá gót ra sau, vỗ tay — 1 phút.",
                "Nghỉ chủ động 1 phút (đi bộ tại chỗ).",
                "Lặp lại 4 vòng với nhạc nhanh dần."
            ),
            heartBenefit = "Cardio cường độ vừa, cải thiện sức bền tim và tâm trạng, dễ tập đều đặn.",
            safety = listOf("Đi giày đế mềm, sàn không trơn.")
        ),
        "swimming" to ExerciseGuide(
            summary = "Bơi chậm liên tục hoặc bơi xen kẽ nghỉ, ít áp lực lên khớp.",
            warmUp = "5 phút đi bộ trong nước hoặc bơi thật chậm.",
            steps = listOf(
                "Bơi 1 vòng hồ (25 m) chậm, nghỉ 30 giây.",
                "Lặp lại 8–12 vòng, giữ hơi thở đều.",
                "Có thể xen kẽ đạp chân với phao bám.",
                "5 phút cuối bơi thật chậm để thả lỏng."
            ),
            heartBenefit = "Tập toàn thân, tăng sức bền tim phổi; nước mát giúp nhịp tim khi tập thấp hơn trên cạn.",
            safety = listOf("Không bơi một mình.", "Không xuống nước ngay sau khi ăn no.")
        ),
        "hiit" to ExerciseGuide(
            summary = "Xen kẽ 30 giây gắng sức tối đa và 30–60 giây nghỉ.",
            warmUp = "7–10 phút khởi động kỹ, tăng dần cường độ.",
            steps = listOf(
                "Jumping jack 30 giây — nghỉ 30 giây.",
                "Squat nhảy 30 giây — nghỉ 30 giây.",
                "Mountain climber 30 giây — nghỉ 30 giây.",
                "Chạy nước rút tại chỗ 30 giây — nghỉ 60 giây.",
                "Lặp lại 3–4 vòng."
            ),
            heartBenefit = "Tăng VO₂max nhanh, cải thiện độ nhạy insulin — chỉ dành cho người tim mạch ổn định.",
            safety = listOf(
                "KHÔNG phù hợp người tăng huyết áp chưa kiểm soát hoặc nguy cơ tim mạch cao.",
                "Dừng ngay nếu đau ngực, choáng váng, tim đập loạn nhịp."
            )
        ),
        "strength" to ExerciseGuide(
            summary = "Bài kháng lực với trọng lượng cơ thể hoặc tạ nhẹ.",
            warmUp = DEFAULT_WARMUP,
            steps = listOf(
                "Squat 3 hiệp × 12 lần.",
                "Hít đất (có thể chống gối) 3 hiệp × 10 lần.",
                "Chèo tạ / chai nước 3 hiệp × 12 lần mỗi tay.",
                "Lunge 3 hiệp × 10 lần mỗi chân.",
                "Nghỉ 60–90 giây giữa các hiệp."
            ),
            heartBenefit = "Tăng khối cơ giúp chuyển hóa đường, mỡ tốt hơn; AHA khuyến nghị 2 buổi/tuần.",
            safety = listOf(
                "Thở ra khi đẩy/nâng, hít vào khi hạ — không nín thở (gây tăng huyết áp đột ngột).",
                "Chọn mức tạ nâng được 12 lần thoải mái."
            )
        ),
        "crossfit" to ExerciseGuide(
            summary = "Chuỗi bài chức năng cường độ cao, kết hợp sức mạnh và sức bền.",
            warmUp = "10 phút khởi động kỹ: chạy nhẹ, xoay khớp, động tác mô phỏng.",
            steps = listOf(
                "Burpee 10 lần.",
                "Kettlebell / chai nước swing 15 lần.",
                "Box jump hoặc bước bục 10 lần.",
                "Plank 40 giây.",
                "Lặp lại nhiều vòng nhất có thể trong 15–20 phút, nghỉ khi cần."
            ),
            heartBenefit = "Nâng cao sức bền tim phổi và sức mạnh — chỉ dành cho người đã tập quen.",
            safety = listOf(
                "Không phù hợp người có nguy cơ tim mạch trung bình trở lên.",
                "Ưu tiên kỹ thuật đúng hơn tốc độ."
            )
        ),
        "boxing" to ExerciseGuide(
            summary = "Đấm bao / đấm gió kết hợp di chuyển chân liên tục.",
            warmUp = "5 phút nhảy dây nhẹ hoặc bước nhún tại chỗ.",
            steps = listOf(
                "Đấm thẳng tay trước – tay sau (jab – cross) 1 phút.",
                "Đấm móc hai bên 1 phút.",
                "Né người + bước chân 1 phút.",
                "Nghỉ 1 phút.",
                "Lặp lại 5–6 hiệp."
            ),
            heartBenefit = "Cardio cường độ cao, đốt nhiều năng lượng và giải tỏa căng thẳng.",
            safety = listOf("Quấn băng tay khi đấm bao.", "Người huyết áp cao chỉ nên đấm gió nhẹ.")
        )
    )

    fun forId(id: String): ExerciseGuide? = guides[id.removePrefix("ga_")]
}
