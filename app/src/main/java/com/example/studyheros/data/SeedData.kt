package com.example.studyheros.data

// shortcut: 6 chunks per question (spec says ~20), in-memory seed instead of Firestore; upgrade when Firestore is wired.
object SeedData {
    val topics = listOf(
        Topic("work", "Học tập và công việc", "💼", 1),
        Topic("home", "Quê quán", "🏡", 2),
        Topic("free", "Thời gian rảnh", "🎧", 3),
    )

    private fun c(id: String, t: String, text: String, meaning: String, ex: String, vi: String, vararg v: String) =
        Chunk(id, t, text, meaning, ex, v.toList(), vi)

    val chunks = listOf(
        c("w1", "work", "play an important role", "đóng vai trò quan trọng", "Teachers play an important role in our lives.", "Giáo viên đóng vai trò quan trọng trong cuộc sống của chúng ta."),
        c("w2", "work", "stay focused", "giữ sự tập trung", "I use a timer to stay focused.", "Tôi dùng đồng hồ hẹn giờ để giữ sự tập trung."),
        c("w3", "work", "meet the deadline", "kịp hạn chót", "We worked late to meet the deadline.", "Chúng tôi làm việc muộn để kịp hạn chót."),
        c("w4", "work", "take a break", "nghỉ giải lao", "I take a break every hour.", "Tôi nghỉ giải lao mỗi giờ.", "took a break"),
        c("w5", "work", "make progress", "tiến bộ", "I want to make progress every day.", "Tôi muốn tiến bộ mỗi ngày.", "made progress"),
        c("w6", "work", "work as a team", "làm việc nhóm", "We work as a team on every project.", "Chúng tôi làm việc nhóm trong mọi dự án."),
        c("w7", "work", "learn from mistakes", "học từ sai lầm", "Smart people learn from mistakes.", "Người thông minh học từ sai lầm."),
        c("w8", "work", "manage my time", "quản lý thời gian của tôi", "It is hard to manage my time during exams.", "Thật khó để quản lý thời gian của tôi trong mùa thi."),
        c("w9", "work", "get used to", "dần quen với", "I am getting used to the new schedule.", "Tôi đang dần quen với lịch trình mới.", "got used to", "getting used to"),
        c("w10", "work", "look forward to", "mong chờ", "I look forward to the weekend.", "Tôi mong chờ cuối tuần."),
        c("w11", "work", "hand in the report", "nộp báo cáo", "I handed in the report on Monday.", "Tôi đã nộp báo cáo vào thứ Hai.", "handed in the report"),
        c("w12", "work", "keep up with", "theo kịp", "It is hard to keep up with new technology.", "Thật khó để theo kịp công nghệ mới.", "kept up with"),
        c("h1", "home", "grow up in", "lớn lên ở", "I grew up in a small town.", "Tôi lớn lên ở một thị trấn nhỏ.", "grew up in"),
        c("h2", "home", "be famous for", "nổi tiếng về", "My city is famous for its coffee.", "Thành phố của tôi nổi tiếng về cà phê."),
        c("h3", "home", "come from", "đến từ", "I come from Da Lat.", "Tôi đến từ Đà Lạt.", "came from"),
        c("h4", "home", "be located in", "nằm ở", "My village is located in the south.", "Làng của tôi nằm ở miền Nam."),
        c("h5", "home", "miss the food", "nhớ đồ ăn", "I really miss the food back home.", "Tôi rất nhớ đồ ăn ở quê nhà."),
        c("h6", "home", "move away from", "chuyển đi khỏi", "I moved away from home for university.", "Tôi chuyển đi khỏi nhà để học đại học.", "moved away from"),
        c("h7", "home", "go back to", "quay trở về", "I go back to my hometown every Tet.", "Tôi quay trở về quê mỗi dịp Tết.", "went back to"),
        c("h8", "home", "be close to nature", "gần gũi với thiên nhiên", "My hometown is close to nature.", "Quê tôi gần gũi với thiên nhiên."),
        c("h9", "home", "have a lot of memories", "có nhiều kỷ niệm", "I have a lot of memories there.", "Tôi có nhiều kỷ niệm ở đó.", "had a lot of memories"),
        c("h10", "home", "the people are friendly", "người dân thân thiện", "The people are friendly and kind.", "Người dân thân thiện và tốt bụng."),
        c("h11", "home", "a peaceful place", "một nơi yên bình", "It is a peaceful place to live.", "Đó là một nơi yên bình để sống."),
        c("h12", "home", "show someone around", "dẫn ai đó đi tham quan", "I love to show someone around the old town.", "Tôi thích dẫn ai đó đi tham quan khu phố cổ.", "showed someone around"),
        c("f1", "free", "spend time on", "dành thời gian cho", "I spend time on my hobbies.", "Tôi dành thời gian cho sở thích của mình."),
        c("f2", "free", "hang out with", "đi chơi với", "I hang out with friends on Sundays.", "Tôi đi chơi với bạn bè vào Chủ nhật.", "hung out with"),
        c("f3", "free", "be into", "rất thích, mê", "I am into photography.", "Tôi rất mê nhiếp ảnh."),
        c("f4", "free", "go for a walk", "đi dạo", "I go for a walk after dinner.", "Tôi đi dạo sau bữa tối.", "went for a walk"),
        c("f5", "free", "watch a movie", "xem phim", "We watch a movie every Friday.", "Chúng tôi xem phim mỗi thứ Sáu."),
        c("f6", "free", "listen to music", "nghe nhạc", "I listen to music on the bus.", "Tôi nghe nhạc trên xe buýt."),
        c("f7", "free", "try something new", "thử điều gì đó mới", "I like to try something new.", "Tôi thích thử điều gì đó mới.", "tried something new"),
        c("f8", "free", "chill out", "thư giãn", "I chill out with a good book.", "Tôi thư giãn với một cuốn sách hay."),
        c("f9", "free", "play video games", "chơi điện tử", "He plays video games at night.", "Anh ấy chơi điện tử vào buổi tối."),
        c("f10", "free", "catch up with", "gặp gỡ, cập nhật tin tức", "I catch up with old friends online.", "Tôi cập nhật tin tức với bạn cũ qua mạng.", "caught up with"),
        c("f11", "free", "take up a hobby", "bắt đầu một sở thích", "She took up a hobby last year.", "Cô ấy bắt đầu một sở thích vào năm ngoái.", "took up a hobby"),
        c("f12", "free", "relax at home", "thư giãn ở nhà", "I relax at home on rainy days.", "Tôi thư giãn ở nhà vào những ngày mưa."),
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
