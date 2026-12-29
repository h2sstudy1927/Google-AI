package com.example.data.local

import com.example.data.model.ExamTest
import com.example.data.model.Question

/**
 * RRB Clerk Mains — Current Affairs Mock Test 01 (100 MCQs across Jul–Nov 2026).
 * Source: public/assets/aistudio/RRB_Clerk_Google_Form_Creator__1__9b29731b.gs
 * Scoring: +1.00 for correct, -0.25 for wrong, 0 for unanswered.
 */
object RrbClerkMockData {

  const val TEST_ID = "mock_rrb_clerk_ca_01"
  const val CATEGORY_ID = "BANKING"

  fun createCategoryEntity(): ExamCategoryEntity = ExamCategoryEntity(
    id = CATEGORY_ID,
    title = "RRB & BANKING EXAMS",
    subtitle = "Mocks • Current Affairs & Banking",
    badge = "IBPS RRB • CLERK MAINS",
    subCategoryTag = "RRB CLERK • PO • SBI • IBPS",
    iconEmoji = "🏦",
    topics = "Monthly Current Affairs (Jul–Nov 2026), Banking Awareness, General Awareness",
    displayOrder = 6,
    isActive = true,
    totalTestsCount = 1
  )

  fun createMockTest(): ExamTest = ExamTest(
    id = TEST_ID,
    title = "RRB Clerk Mains — Current Affairs Mock Test 01",
    category = CATEGORY_ID,
    subject = "Current Affairs (Jul–Nov 2026)",
    durationMinutes = 25,
    totalMarks = 100,
    description = "100 MCQs across July–November 2026 (20 questions per month) | Duration: 25 minutes | Total: 100 marks (+1.00 correct, -0.25 wrong, 0 unanswered).",
    questions = questions
  )

  private fun q(id: Int, month: String, text: String, options: List<String>, ans: Int): Question =
    Question(
      id = id,
      topic = month,
      question = text,
      options = options,
      correctIndex = ans,
      explanation = "Correct answer: ${options[ans]} ($month Current Affairs)."
    )

  private val questions: List<Question> = listOf(
    // ==================== JULY 2026 (Q1–Q20) ====================
    q(1, "July 2026", "Sarnath became India's 45th UNESCO World Heritage Site. Where is it located?", listOf("Bihar", "Uttar Pradesh", "Gujarat", "Madhya Pradesh"), 1),
    q(2, "July 2026", "According to the July PDF, which country won the FIFA World Cup 2026?", listOf("Argentina", "France", "Spain", "England"), 2),
    q(3, "July 2026", "Who was the runner-up in FIFA World Cup 2026?", listOf("France", "Argentina", "Germany", "Brazil"), 1),
    q(4, "July 2026", "Who won the Golden Boot in FIFA World Cup 2026?", listOf("Lionel Messi", "Rodri", "Kylian Mbappé", "Harry Kane"), 2),
    q(5, "July 2026", "Who received the Golden Ball in FIFA World Cup 2026?", listOf("Rodri", "Lionel Messi", "Kylian Mbappé", "Pau Cubarsí"), 0),
    q(6, "July 2026", "Who won the Best Goalkeeper (Golden Glove) award in FIFA World Cup 2026?", listOf("Emiliano Martínez", "Unai Simón", "Thibaut Courtois", "Alisson Becker"), 1),
    q(7, "July 2026", "Which country received the FIFA World Cup 2026 Fair Play Award?", listOf("Spain", "Argentina", "Netherlands", "France"), 2),
    q(8, "July 2026", "Which film won the Best Feature Film Providing Wholesome Entertainment award at the 72nd National Film Awards?", listOf("Article 370", "Kalki 2898 AD", "Chandu Champion", "Srikanth"), 0),
    q(9, "July 2026", "Who won the Best Actress award at the 72nd National Film Awards?", listOf("Deepika Padukone", "Yami Gautam", "Alia Bhatt", "Rashmika Mandanna"), 1),
    q(10, "July 2026", "What was India's rank in the Environmental Performance Index 2026?", listOf("170", "176", "169", "150"), 1),
    q(11, "July 2026", "Which scheme had a financial outlay of ₹3,030 crore for establishing dedicated chemical parks?", listOf("Samudra Manthan", "BHAVYA Rasayan", "PM Gati Shakti", "National Green Hydrogen Mission"), 1),
    q(12, "July 2026", "Who became the first Chinese woman to win the Fields Medal, according to the July PDF?", listOf("Yu Deng", "Hong Wang", "Maryna Viazovska", "Hannah Fry"), 0),
    q(13, "July 2026", "Which organisation awards the Fields Medal?", listOf("UNESCO", "International Mathematical Union", "World Bank", "Royal Society"), 1),
    q(14, "July 2026", "Neymar belongs to which country?", listOf("Portugal", "Brazil", "Argentina", "Spain"), 1),
    q(15, "July 2026", "ICMR-MINDS project won which category of award at the National Awards for e-Governance 2026?", listOf("Gold", "Silver", "Bronze", "Platinum"), 0),
    q(16, "July 2026", "Who was appointed Director General of the Bureau of Police Research and Development?", listOf("Alok Kumar Mittal", "Suman Ray", "Anil Chakravarthy", "Mahesh Pai"), 0),
    q(17, "July 2026", "Which company developed the Bhargavastra counter-drone system?", listOf("DRDO", "Solar Defence and Aerospace Ltd.", "HAL", "Bharat Electronics"), 1),
    q(18, "July 2026", "Which state launched the e-Zero FIR system for cyber financial fraud cases?", listOf("Odisha", "Gujarat", "Maharashtra", "Karnataka"), 1),
    q(19, "July 2026", "UFOSS (Underwater Fiber Optic Sensing System) is being developed by which organisation?", listOf("ISRO", "DRDO", "BARC", "CSIR"), 1),
    q(20, "July 2026", "Which country will host the 2030 FIFA World Cup along with Spain and Portugal?", listOf("France", "Morocco", "Germany", "Italy"), 1),

    // ==================== AUGUST 2026 (Q21–Q40) ====================
    q(21, "August 2026", "Who won Miss Universe India 2026?", listOf("Vaishnavi Gannesh", "Anushri Satavlekar", "Kaziah Liz Mejo", "Manika Vishwakarma"), 2),
    q(22, "August 2026", "Where was the Miss Universe India 2026 finale held?", listOf("Mumbai", "Jaipur", "New Delhi", "Kochi"), 2),
    q(23, "August 2026", "Who was the first runner-up of Miss Universe India 2026?", listOf("Kaziah Liz Mejo", "Vaishnavi Gannesh", "Anushri Satavlekar", "Manika Vishwakarma"), 2),
    q(24, "August 2026", "Glaw Lake, India's 101st Ramsar site, is located in which state?", listOf("Assam", "Sikkim", "Arunachal Pradesh", "Nagaland"), 2),
    q(25, "August 2026", "Glaw Lake is located in which protected area?", listOf("Namdapha National Park", "Kamlang Tiger Reserve and Wildlife Sanctuary", "Dibru-Saikhowa National Park", "Kaziranga National Park"), 1),
    q(26, "August 2026", "Who announced the designation of Glaw Lake as a Ramsar site?", listOf("Amit Shah", "Bhupender Yadav", "Gajendra Singh Shekhawat", "Kiren Rijiju"), 1),
    q(27, "August 2026", "Which country hosted COP17 of the UN Convention to Combat Desertification?", listOf("India", "Japan", "Mongolia", "China"), 2),
    q(28, "August 2026", "What was the theme of COP17 UNCCD?", listOf("One Earth, One Future", "Restoring Land. Restoring Hope.", "Land for Life", "Our Planet, Our Responsibility"), 1),
    q(29, "August 2026", "Who became the first Indian woman pilot to clear the Fighter Combat Leader Course?", listOf("Avani Chaturvedi", "Mohana Singh", "Bhawana Kanth", "Shivangi Singh"), 1),
    q(30, "August 2026", "Where is the Tactics and Air Combat Development Establishment (TACDE) located?", listOf("Gwalior", "Pune", "Bengaluru", "Hyderabad"), 0),
    q(31, "August 2026", "Which Uttar Pradesh dam was recognised as a World Heritage Irrigation Structure?", listOf("Rihand Dam", "Saryu Dam", "Parichha Dam", "Matatila Dam"), 2),
    q(32, "August 2026", "Parichha Dam is built across which river?", listOf("Betwa", "Yamuna", "Ganga", "Ken"), 0),
    q(33, "August 2026", "Samudra Manthan scheme is related to which sector?", listOf("Renewable energy", "Offshore oil and gas exploration", "Deep-sea fisheries", "Offshore wind energy"), 1),
    q(34, "August 2026", "What is the total outlay of the Samudra Manthan scheme?", listOf("₹54,084 crore", "₹84,084 crore", "₹64,084 crore", "₹74,084 crore"), 2),
    q(35, "August 2026", "Samudra Manthan scheme is under which ministry?", listOf("Ministry of Coal", "Ministry of Petroleum and Natural Gas", "Ministry of Power", "Ministry of New and Renewable Energy"), 1),
    q(36, "August 2026", "Which team won the Durand Cup 2026?", listOf("Mohun Bagan", "East Bengal", "FC Goa", "NorthEast United"), 0),
    q(37, "August 2026", "Which bank launched the 'Max For Seniors' and 'Max For Her' savings accounts?", listOf("SBI", "HDFC Bank", "Axis Bank", "ICICI Bank"), 1),
    q(38, "August 2026", "Which new freshwater catfish species was discovered in Odisha's Budhabalanga River?", listOf("Pseudolaguvia khairii", "Clarias batrachus", "Wallago attu", "Mystus tengara"), 0),
    q(39, "August 2026", "Where did the Indian Navy launch the next-generation offshore patrol vessel Shruti?", listOf("Mumbai", "Kochi", "Kolkata", "Visakhapatnam"), 2),
    q(40, "August 2026", "Which state launched the Bidesh Sikhyabruti scholarship scheme for SC/ST students pursuing overseas studies?", listOf("Jharkhand", "Odisha", "West Bengal", "Chhattisgarh"), 1),

    // ==================== SEPTEMBER 2026 (Q41–Q60) ====================
    q(41, "September 2026", "Who received the Dadasaheb Phalke Award 2026 for the year 2024, according to the PDF?", listOf("Rajinikanth", "Mithun Chakraborty", "Anant Nag", "Allu Arjun"), 2),
    q(42, "September 2026", "Who was the first recipient of the Dadasaheb Phalke Award?", listOf("Devika Rani", "Satyajit Ray", "Dilip Kumar", "Prithviraj Kapoor"), 0),
    q(43, "September 2026", "What was India's rank in the Global Gender Gap Index 2026?", listOf("125", "131", "130", "135"), 1),
    q(44, "September 2026", "Which organisation released the Global Gender Gap Index 2026?", listOf("UNDP", "World Economic Forum", "World Bank", "IMF"), 1),
    q(45, "September 2026", "Which country ranked first in the Global Gender Gap Index 2026?", listOf("Finland", "Norway", "Iceland", "Sweden"), 2),
    q(46, "September 2026", "Which team won the Duleep Trophy 2026–27?", listOf("South Zone", "Central Zone", "East Zone", "West Zone"), 2),
    q(47, "September 2026", "Who was Player of the Series in the Duleep Trophy 2026–27?", listOf("Ishan Kishan", "Tilak Varma", "Ruturaj Gaikwad", "Shubman Gill"), 1),
    q(48, "September 2026", "Who was the highest run-scorer in the Duleep Trophy 2026–27, according to the PDF?", listOf("Tilak Varma", "Ishan Kishan", "Abhishek Sharma", "Yashasvi Jaiswal"), 1),
    q(49, "September 2026", "Which country hosted the 18th BRICS Summit 2026?", listOf("India", "Brazil", "Russia", "China"), 0),
    q(50, "September 2026", "Where was the 18th BRICS Summit 2026 held?", listOf("Pragati Maidan", "Bharat Mandapam", "Vigyan Bhawan", "Yashobhoomi"), 1),
    q(51, "September 2026", "What was the theme of the 18th BRICS Summit 2026?", listOf("One World, One Future", "Building Resilience, Innovation, Cooperation and Sustainability", "Stronger Together", "Inclusive Growth for All"), 1),
    q(52, "September 2026", "Where did India propose the BRICS Risk Lab?", listOf("Mumbai", "GIFT City, Gujarat", "Hyderabad", "Bengaluru"), 1),
    q(53, "September 2026", "Which launch vehicle was used to launch EOS-05?", listOf("PSLV-C60", "GSLV-F15", "GSLV-F17", "SSLV-D4"), 2),
    q(54, "September 2026", "EOS-05 was launched from which space centre?", listOf("Thumba", "Satish Dhawan Space Centre", "Vikram Sarabhai Space Centre", "U R Rao Satellite Centre"), 1),
    q(55, "September 2026", "Who received the Tenzing Norgay National Adventure Award 2024 for lifetime achievement?", listOf("Baljeet Kaur", "Skalzang Rigzin", "Shiv Prasad Chamoli", "Rimo Saha"), 1),
    q(56, "September 2026", "Which IIT signed two MoUs with CISF to boost cybersecurity and anti-drone capabilities?", listOf("IIT Delhi", "IIT Kanpur", "IIT Bombay", "IIT Madras"), 1),
    q(57, "September 2026", "Who was appointed RBI Executive Director from September 1, 2026?", listOf("Jayanti Prasad", "Suman Ray", "Kamlesh Chandra Varshney", "Rahul Madan"), 1),
    q(58, "September 2026", "Where was the 28th Western Zonal Council meeting held?", listOf("Panaji", "Jaipur", "Mumbai", "Ahmedabad"), 0),
    q(59, "September 2026", "Where is the SST-1 Tokamak, known as India's artificial sun, located?", listOf("Pune", "Gandhinagar", "Chennai", "Bengaluru"), 1),
    q(60, "September 2026", "Who became India's most-capped women's hockey player?", listOf("Rani Rampal", "Savita Punia", "Deep Grace Ekka", "Vandana Katariya"), 1),

    // ==================== OCTOBER 2026 (Q61–Q80) ====================
    q(61, "October 2026", "What was India's rank in the Global Hunger Index 2026?", listOf("100", "102", "105", "112"), 0),
    q(62, "October 2026", "Which organisations released the Global Hunger Index?", listOf("UNDP and World Bank", "Concern Worldwide and Welthungerhilfe", "WHO and UNICEF", "WEF and IMF"), 1),
    q(63, "October 2026", "Which of the following is NOT one of the four Global Hunger Index indicators?", listOf("Undernourishment", "Child stunting", "Child wasting", "Adult literacy"), 3),
    q(64, "October 2026", "Who won the men's Ballon d’Or 2026, according to the PDF?", listOf("Kylian Mbappé", "Lamine Yamal", "Harry Kane", "Lionel Messi"), 2),
    q(65, "October 2026", "Who won the women's Ballon d’Or 2026?", listOf("Alexia Putellas", "Aitana Bonmatí", "Sam Kerr", "Marta"), 0),
    q(66, "October 2026", "Who won the Kopa Trophy in 2026?", listOf("Harry Kane", "Lamine Yamal", "Rodri", "Unai Simón"), 1),
    q(67, "October 2026", "Who received the Yashin Trophy in 2026?", listOf("Rodri", "Unai Simón", "Lionel Messi", "Harry Kane"), 1),
    q(68, "October 2026", "What was India's rank in the Rule of Law Index 2026?", listOf("88th", "86th", "87th", "90th"), 2),
    q(69, "October 2026", "Which organisation released the Rule of Law Index?", listOf("World Justice Project", "World Economic Forum", "World Bank", "Transparency International"), 0),
    q(70, "October 2026", "Who won the 2026 Ramanujan Prize for Young Mathematicians?", listOf("Mahesh Kakde", "Neena Gupta", "Amalendu Krishna", "Ritabrata Munshi"), 0),
    q(71, "October 2026", "In which year was the Ramanujan Prize established?", listOf("2000", "2005", "2010", "2015"), 1),
    q(72, "October 2026", "Where was the first BIMSTEC Home Ministers' Meeting held?", listOf("New Delhi", "Dhaka", "Bangkok", "Kathmandu"), 0),
    q(73, "October 2026", "Which declaration was adopted at the first BIMSTEC Home Ministers' Meeting?", listOf("Bangkok Declaration", "Delhi Declaration", "Dhaka Declaration", "Colombo Declaration"), 1),
    q(74, "October 2026", "What is the headquarters of BIMSTEC?", listOf("New Delhi", "Dhaka", "Bangkok", "Kathmandu"), 1),
    q(75, "October 2026", "What position did Bihar Museum secure in the World's 100 Best Museums 2026 list?", listOf("7th", "8th", "9th", "10th"), 1),
    q(76, "October 2026", "Who designed Bihar Museum in Patna?", listOf("Fumihiko Maki", "Norman Foster", "Zaha Hadid", "B. V. Doshi"), 0),
    q(77, "October 2026", "Who was appointed MD and CEO of HDFC Bank, according to the October PDF?", listOf("Anup Kumar Saha", "Anup Bagchi", "S.C.L. Das", "Mahesh Pai"), 1),
    q(78, "October 2026", "Which bank became Apple's first banking partner in India?", listOf("SBI", "Axis Bank", "HDFC Bank", "ICICI Bank"), 1),
    q(79, "October 2026", "Who won the ICC Men's Player of the Month award for September 2026?", listOf("Shubman Gill", "Virat Kohli", "Rohit Sharma", "Jasprit Bumrah"), 0),
    q(80, "October 2026", "Which city will host the 2029 World Weightlifting Championships?", listOf("Mumbai", "Ahmedabad", "New Delhi", "Pune"), 1),

    // ==================== NOVEMBER 2026 (Q81–Q100) ====================
    q(81, "November 2026", "Who won the Miss Universe 2026 title, according to the November PDF?", listOf("Jennifer Barreto", "Melissa Núñez", "Clara Vegas", "Kaziah Liz Mejo"), 0),
    q(82, "November 2026", "Where was the 75th Miss Universe pageant held?", listOf("India", "Puerto Rico", "Mexico", "Dominican Republic"), 1),
    q(83, "November 2026", "What was India's rank in the Asia Power Index 2026?", listOf("4th", "3rd", "5th", "6th"), 1),
    q(84, "November 2026", "Which institute released the Asia Power Index?", listOf("World Economic Forum", "Lowy Institute", "SIPRI", "World Bank"), 1),
    q(85, "November 2026", "Who won the Booker Prize 2026, according to the PDF?", listOf("Kazuo Ishiguro", "David Szalay", "Salman Rushdie", "M. John Harrison"), 3),
    q(86, "November 2026", "What was the title of M. John Harrison's winning novel?", listOf("The End of Everything", "Taiwan Travelogue", "The Promise", "Orbital"), 0),
    q(87, "November 2026", "Who won the International Booker Prize 2026 for Taiwan Travelogue?", listOf("Yang Shuang-zi", "M. John Harrison", "David Szalay", "Han Kang"), 0),
    q(88, "November 2026", "Which team won the 2026–27 Irani Cup?", listOf("Jammu & Kashmir", "Vidarbha", "Rest of India", "Mumbai"), 1),
    q(89, "November 2026", "Which country hosted COP31 in 2026?", listOf("Türkiye", "Germany", "Japan", "France"), 0),
    q(90, "November 2026", "Which city hosted COP31?", listOf("Istanbul", "Antalya", "Ankara", "Izmir"), 1),
    q(91, "November 2026", "Who was the president of COP31, according to the PDF?", listOf("Murat Kurum", "Recep Tayyip Erdoğan", "António Guterres", "Simon Stiell"), 0),
    q(92, "November 2026", "Which country is scheduled to host COP32?", listOf("Ethiopia", "Brazil", "India", "Australia"), 0),
    q(93, "November 2026", "What was India's rank in the Climate Change Performance Index 2027?", listOf("28th", "11th", "8th", "12th"), 0),
    q(94, "November 2026", "Which three organisations released the Climate Change Performance Index?", listOf("Germanwatch, New Climate Institute and Climate Action Network", "UNEP, WMO and WHO", "WEF, IMF and World Bank", "UNDP, FAO and UNESCO"), 0),
    q(95, "November 2026", "Where was ESTIC 2026 organised?", listOf("Pragati Maidan", "Bharat Mandapam, New Delhi", "Vigyan Bhawan", "Yashobhoomi"), 1),
    q(96, "November 2026", "What was the theme of ESTIC 2026?", listOf("Creative Minds, Catalysing Science, Empowering Society", "Science for Sustainable Future", "Innovation for All", "Technology for Development"), 0),
    q(97, "November 2026", "According to the World Bank's October 2026 Poverty and Equity Brief, what was India's extreme poverty rate in 2023?", listOf("1.6%", "3.6%", "2.6%", "4.6%"), 2),
    q(98, "November 2026", "According to the November PDF, extreme poverty refers to living on less than how much per day?", listOf("\$2.15", "\$3.00", "\$4.00", "\$5.00"), 1),
    q(99, "November 2026", "Which organisation introduced the UPI Vyapaar Saksham Scheme 2026?", listOf("RBI", "NPCI", "SEBI", "NABARD"), 1),
    q(100, "November 2026", "Which country placed its first reported order for Indian-made railway propulsion systems?", listOf("Japan", "Germany", "France", "Australia"), 0)
  )
}
