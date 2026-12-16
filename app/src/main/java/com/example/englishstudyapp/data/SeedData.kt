package com.example.englishstudyapp.data

// shortcut: 6 chunks per question (spec says ~20), in-memory seed instead of Firestore; upgrade when Firestore is wired.
object SeedData {
    val topics = listOf(
        Topic("work", "Học tập và công việc", "💼", 1),
        Topic("home", "Quê quán", "🏡", 2),
        Topic("free", "Thời gian rảnh", "🎧", 3),
    )

    private fun c(id: String, t: String, text: String, meaning: String, ex: String, vararg v: String) =
        Chunk(id, t, text, meaning, ex, v.toList())

    val chunks = listOf(
        c("w1", "work", "play an important role", "đóng vai trò quan trọng", "Teachers play an important role in our lives."),
        c("w2", "work", "stay focused", "giữ sự tập trung", "I use a timer to stay focused."),
        c("w3", "work", "meet the deadline", "kịp hạn chót", "We worked late to meet the deadline."),
        c("w4", "work", "take a break", "nghỉ giải lao", "I take a break every hour.", "took a break"),
        c("w5", "work", "make progress", "tiến bộ", "I want to make progress every day.", "made progress"),
        c("w6", "work", "work as a team", "làm việc nhóm", "We work as a team on every project."),
        c("w7", "work", "learn from mistakes", "học từ sai lầm", "Smart people learn from mistakes."),
        c("w8", "work", "manage my time", "quản lý thời gian của tôi", "It is hard to manage my time during exams."),
        c("w9", "work", "get used to", "dần quen với", "I am getting used to the new schedule.", "got used to", "getting used to"),
        c("w10", "work", "look forward to", "mong chờ", "I look forward to the weekend."),
        c("w11", "work", "hand in the report", "nộp báo cáo", "I handed in the report on Monday.", "handed in the report"),
        c("w12", "work", "keep up with", "theo kịp", "It is hard to keep up with new technology.", "kept up with"),
        c("h1", "home", "grow up in", "lớn lên ở", "I grew up in a small town.", "grew up in"),
        c("h2", "home", "be famous for", "nổi tiếng về", "My city is famous for its coffee."),
        c("h3", "home", "come from", "đến từ", "I come from Da Lat.", "came from"),
        c("h4", "home", "be located in", "nằm ở", "My village is located in the south."),
        c("h5", "home", "miss the food", "nhớ đồ ăn", "I really miss the food back home."),
        c("h6", "home", "move away from", "chuyển đi khỏi", "I moved away from home for university.", "moved away from"),
        c("h7", "home", "go back to", "quay trở về", "I go back to my hometown every Tet.", "went back to"),
        c("h8", "home", "be close to nature", "gần gũi với thiên nhiên", "My hometown is close to nature."),
        c("h9", "home", "have a lot of memories", "có nhiều kỷ niệm", "I have a lot of memories there.", "had a lot of memories"),
        c("h10", "home", "the people are friendly", "người dân thân thiện", "The people are friendly and kind."),
        c("h11", "home", "a peaceful place", "một nơi yên bình", "It is a peaceful place to live."),
        c("h12", "home", "show someone around", "dẫn ai đó đi tham quan", "I love to show someone around the old town.", "showed someone around"),
        c("f1", "free", "spend time on", "dành thời gian cho", "I spend time on my hobbies."),
        c("f2", "free", "hang out with", "đi chơi với", "I hang out with friends on Sundays.", "hung out with"),
        c("f3", "free", "be into", "rất thích, mê", "I am into photography."),
        c("f4", "free", "go for a walk", "đi dạo", "I go for a walk after dinner.", "went for a walk"),
        c("f5", "free", "watch a movie", "xem phim", "We watch a movie every Friday."),
        c("f6", "free", "listen to music", "nghe nhạc", "I listen to music on the bus."),
        c("f7", "free", "try something new", "thử điều gì đó mới", "I like to try something new.", "tried something new"),
        c("f8", "free", "chill out", "thư giãn", "I chill out with a good book."),
        c("f9", "free", "play video games", "chơi điện tử", "He plays video games at night."),
        c("f10", "free", "catch up with", "gặp gỡ, cập nhật tin tức", "I catch up with old friends online.", "caught up with"),
        c("f11", "free", "take up a hobby", "bắt đầu một sở thích", "She took up a hobby last year.", "took up a hobby"),
        c("f12", "free", "relax at home", "thư giãn ở nhà", "I relax at home on rainy days."),
    )

    private fun q(id: String, t: String, text: String, vararg ids: String) = Question(id, t, text, ids.toList())

    val questions = listOf(
        q("w-1", "work", "Why are your studies or your job important to you?", "w1", "w2", "w5", "w7", "w9", "w12"),
        q("w-2", "work", "How do you handle a tight deadline?", "w3", "w4", "w8", "w6", "w2", "w11"),
        q("w-3", "work", "What do you look forward to at work or school?", "w10", "w5", "w6", "w1", "w9", "w4"),
        q("w-4", "work", "How do you keep up with new things?", "w12", "w7", "w8", "w9", "w5", "w10"),
        q("h-1", "home", "Where did you grow up?", "h1", "h3", "h4", "h10", "h11", "h9"),
        q("h-2", "home", "What is your hometown famous for?", "h2", "h4", "h5", "h8", "h10", "h12"),
        q("h-3", "home", "Do you miss your hometown?", "h5", "h6", "h7", "h9", "h1", "h3"),
        q("h-4", "home", "Would you show a friend around your town?", "h12", "h2", "h8", "h11", "h7", "h4"),
        q("f-1", "free", "What do you usually do in your free time?", "f1", "f3", "f4", "f5", "f6", "f8"),
        q("f-2", "free", "How do you spend weekends with friends?", "f2", "f10", "f5", "f9", "f1", "f4"),
        q("f-3", "free", "Have you tried any new hobbies lately?", "f11", "f7", "f3", "f1", "f9", "f6"),
        q("f-4", "free", "How do you relax after a long day?", "f8", "f12", "f6", "f5", "f4", "f3"),
    )
}
