package com.example.data

object StarterContent {

    val subjects: List<String> = listOf(
        "Mathematics",
        "English Language",
        "Computer Science",
        "General Science",
        "Geography",
        "History",
        "Basic Programming",
        "Technology Education"
    )

    val games: List<GameCatalogItem> = listOf(
        GameCatalogItem(
            id = GameKeys.MATH,
            gameKey = GameKeys.MATH,
            title = "Mathematics Challenge",
            subtitle = "Solve rapid arithmetic & algebra drills",
            category = "Math",
            instructions = "Answer as many math equations as possible before the timer runs out. Higher difficulty introduces multiplication, division, and two-step expressions with bonus XP multipliers.",
            featured = true,
            active = true,
            hasTimer = true,
            orderIndex = 1
        ),
        GameCatalogItem(
            id = GameKeys.GENERAL_KNOWLEDGE,
            gameKey = GameKeys.GENERAL_KNOWLEDGE,
            title = "General Knowledge Quiz",
            subtitle = "Test your awareness across the world",
            category = "Quiz",
            instructions = "Select the correct answer from four choices for each world trivia question. Streaks multiply your points, and instant explanations help you learn after every round.",
            featured = true,
            active = true,
            hasTimer = true,
            orderIndex = 2
        ),
        GameCatalogItem(
            id = GameKeys.WORD_GUESS,
            gameKey = GameKeys.WORD_GUESS,
            title = "Word Guessing Game",
            subtitle = "Crack hidden tech & knowledge words",
            category = "Words",
            instructions = "Guess the secret word letter by letter using the clue provided. You have 6 wrong attempts per round—every solved word grants points based on remaining lives.",
            featured = true,
            active = true,
            hasTimer = false,
            orderIndex = 3
        ),
        GameCatalogItem(
            id = GameKeys.MEMORY_MATCH,
            gameKey = GameKeys.MEMORY_MATCH,
            title = "Memory Matching Game",
            subtitle = "Match cyber symbol pairs in fewer moves",
            category = "Brain",
            instructions = "Flip two tiles at a time to locate matching symbol pairs. Clear the entire board with the fewest moves and fastest time for maximum score and combo XP.",
            featured = true,
            active = true,
            hasTimer = true,
            orderIndex = 4
        ),
        GameCatalogItem(
            id = GameKeys.BRAIN_PUZZLE,
            gameKey = GameKeys.BRAIN_PUZZLE,
            title = "Brain Puzzle Game",
            subtitle = "Spot hidden logic & number patterns",
            category = "Logic",
            instructions = "Analyze each sequence, riddle, or logic grid carefully and select the missing value. Accuracy and speed combine to boost your final rating.",
            featured = false,
            active = true,
            hasTimer = true,
            orderIndex = 5
        ),
        GameCatalogItem(
            id = GameKeys.NUMBER_PUZZLE,
            gameKey = GameKeys.NUMBER_PUZZLE,
            title = "Number Puzzle Game",
            subtitle = "Slide tiles into numerical order",
            category = "Puzzle",
            instructions = "Tap tiles adjacent to the empty slot to slide them until numbers are arranged 1 to 8 in order. Solve in fewer moves for higher scores and bonus achievements.",
            featured = false,
            active = true,
            hasTimer = true,
            orderIndex = 6
        ),
        GameCatalogItem(
            id = GameKeys.REACTION_SPEED,
            gameKey = GameKeys.REACTION_SPEED,
            title = "Reaction Speed Game",
            subtitle = "Test millisecond reflex precision",
            category = "Reflex",
            instructions = "Wait for the target arena to flash electric neon green, then tap immediately! Complete 5 rounds to compute your average reaction speed in milliseconds.",
            featured = true,
            active = true,
            hasTimer = false,
            orderIndex = 7
        ),
        GameCatalogItem(
            id = GameKeys.GEOGRAPHY,
            gameKey = GameKeys.GEOGRAPHY,
            title = "Geography Challenge",
            subtitle = "Capitals, continents & global landmarks",
            category = "World",
            instructions = "Identify world capitals, major rivers, mountain ranges, and continents before time expires. Review the explanation on every question to master world geography.",
            featured = false,
            active = true,
            hasTimer = true,
            orderIndex = 8
        ),
        GameCatalogItem(
            id = GameKeys.SCIENCE,
            gameKey = GameKeys.SCIENCE,
            title = "Science Quiz",
            subtitle = "Physics, biology, chemistry & space",
            category = "Science",
            instructions = "Answer curated science questions spanning atoms, human biology, planetary science, and energy laws. Earn mastery XP on every correct explanation.",
            featured = false,
            active = true,
            hasTimer = true,
            orderIndex = 9
        ),
        GameCatalogItem(
            id = GameKeys.VOCABULARY,
            gameKey = GameKeys.VOCABULARY,
            title = "English Vocabulary",
            subtitle = "Synonyms, definitions & precision words",
            category = "English",
            instructions = "Pick the exact definition, synonym, or antonym for each vocabulary word. Higher difficulty unlocks advanced academic and professional terminology.",
            featured = false,
            active = true,
            hasTimer = true,
            orderIndex = 10
        ),
        GameCatalogItem(
            id = GameKeys.CURRENT_AFFAIRS,
            gameKey = GameKeys.CURRENT_AFFAIRS,
            title = "Current Affairs Challenge",
            subtitle = "Nigeria & World news, civics & history",
            category = "Current Affairs",
            instructions = "Test your verified knowledge of Nigerian and World Current Affairs across 14 subcategories. Answer within 30 seconds per question in 10, 20, or 30-question modes—or take the Daily Challenge for bonus XP and badges!",
            featured = true,
            active = true,
            hasTimer = true,
            orderIndex = 11
        )
    )

    val lessons: List<Lesson> = listOf(
        // Mathematics
        Lesson(
            id = "lesson_math_1",
            subject = "Mathematics",
            title = "Mastering Order of Operations (PEMDAS)",
            summary = "Evaluate multi-step expressions accurately every time.",
            content = "Mathematical expressions follow a strict universal priority so everyone reaches the same answer:\n\n1. Parentheses (brackets) — simplify everything inside first.\n2. Exponents — compute powers and roots next.\n3. Multiplication and Division — work left to right (equal priority).\n4. Addition and Subtraction — work left to right last.\n\nExample:\nEvaluate 6 + 4 × (5 − 2)²\n• Parentheses: 5 − 2 = 3\n• Exponent: 3² = 9\n• Multiply: 4 × 9 = 36\n• Add: 6 + 36 = 42.",
            practicePrompt = "What is the value of 8 + 2 × (7 − 4)?",
            practiceAnswer = "14",
            explanation = "First compute (7 − 4) = 3, then multiply 2 × 3 = 6, finally add 8 + 6 = 14.",
            difficulty = "BEGINNER",
            durationMinutes = 6,
            xpReward = 50,
            published = true,
            orderIndex = 1
        ),
        Lesson(
            id = "lesson_math_2",
            subject = "Mathematics",
            title = "Percentages, Ratios & Quick Mental Shortcuts",
            summary = "Calculate discounts, growth, and proportions in seconds.",
            content = "A percentage literally means 'per hundred'. Converting percentages to fractions unlocks fast mental math:\n\n• 10%: shift the decimal one place left (10% of 240 = 24)\n• 5%: take half of 10% (5% of 240 = 12)\n• 25%: divide by 4 (25% of 80 = 20)\n• 15%: add 10% + 5%\n\nPro Tip (Reversibility): x% of y equals y% of x. So 16% of 25 is the exact same as 25% of 16, which is 4!",
            practicePrompt = "Use the shortcut: What is 18% of 50?",
            practiceAnswer = "9",
            explanation = "18% of 50 equals 50% of 18, which is simply half of 18 = 9.",
            difficulty = "INTERMEDIATE",
            durationMinutes = 7,
            xpReward = 65,
            published = true,
            orderIndex = 2
        ),
        // English Language
        Lesson(
            id = "lesson_eng_1",
            subject = "English Language",
            title = "Active vs. Passive Voice for Clear Writing",
            summary = "Make your sentences sharper, stronger, and easier to read.",
            content = "In active voice, the subject performs the action: 'The engineer built the app.'\nIn passive voice, the subject receives the action: 'The app was built by the engineer.'\n\nWhen to use Active Voice:\n• Technical docs, storytelling, and persuasive essays.\n• Keeps sentences direct and energetic.\n\nWhen to use Passive Voice:\n• When the actor is unknown or less important than the result ('The server was restarted at midnight.').",
            practicePrompt = "Rewrite in active voice: 'The trophy was lifted by Maya.'",
            practiceAnswer = "Maya lifted the trophy",
            explanation = "Make the doer ('Maya') the subject, followed directly by the verb ('lifted') and the object ('the trophy').",
            difficulty = "BEGINNER",
            durationMinutes = 5,
            xpReward = 50,
            published = true,
            orderIndex = 1
        ),
        Lesson(
            id = "lesson_eng_2",
            subject = "English Language",
            title = "High-Impact Academic Vocabulary",
            summary = "Replace vague words with precise, powerful alternatives.",
            content = "Strong communicators pick exact words:\n\n• Ubiquitous — present or found everywhere.\n• Pragmatic — dealing with things practically and realistically.\n• Lucid — expressed clearly and easy to understand.\n• Resilient — able to recover quickly from difficulties.\n• Concise — giving a lot of information clearly in few words.\n\nTry weaving one new word into a summary sentence each day to lock it into long-term memory.",
            practicePrompt = "Which word means 'expressed clearly and easy to understand'?",
            practiceAnswer = "lucid",
            explanation = "'Lucid' describes writing or thinking that is clear, coherent, and effortless to follow.",
            difficulty = "INTERMEDIATE",
            durationMinutes = 6,
            xpReward = 60,
            published = true,
            orderIndex = 2
        ),
        // Computer Science
        Lesson(
            id = "lesson_cs_1",
            subject = "Computer Science",
            title = "Binary Numbers & How Computers Think",
            summary = "Convert between base-10 and base-2 bits effortlessly.",
            content = "Modern processors represent all data—text, images, games, and audio—using two voltage states: 0 (off) and 1 (on), called bits.\n\nEach bit position is a power of 2 from right to left:\n128 | 64 | 32 | 16 | 8 | 4 | 2 | 1\n\nExample: Binary 1011\n= (1 × 8) + (0 × 4) + (1 × 2) + (1 × 1)\n= 8 + 0 + 2 + 1 = 11 in decimal.\n\nEight bits form 1 byte, which can represent 256 unique values (0 to 255).",
            practicePrompt = "What decimal number does binary 1010 represent?",
            practiceAnswer = "10",
            explanation = "1010 = (1×8) + (0×4) + (1×2) + (0×1) = 8 + 2 = 10.",
            difficulty = "BEGINNER",
            durationMinutes = 7,
            xpReward = 60,
            published = true,
            orderIndex = 1
        ),
        Lesson(
            id = "lesson_cs_2",
            subject = "Computer Science",
            title = "Big-O Notation & Algorithm Efficiency",
            summary = "Compare fast and slow algorithms as data scales.",
            content = "Big-O measures how an algorithm's runtime grows as input size (n) grows:\n\n• O(1) Constant: Instant lookup by array index or hash map key.\n• O(log n) Logarithmic: Binary search cuts the search space in half each step.\n• O(n) Linear: Scanning every element once in a list.\n• O(n log n) Linearithmic: Fast sorting like Merge Sort.\n• O(n²) Quadratic: Nested loops comparing every pair.\n\nChoosing O(log n) instead of O(n) on 1,000,000 items drops worst-case checks from 1,000,000 to just 20!",
            practicePrompt = "What is the Big-O complexity of binary search on a sorted list?",
            practiceAnswer = "O(log n)",
            explanation = "Binary search halves the remaining elements after every comparison, giving logarithmic O(log n) growth.",
            difficulty = "ADVANCED",
            durationMinutes = 9,
            xpReward = 80,
            published = true,
            orderIndex = 2
        ),
        // General Science
        Lesson(
            id = "lesson_sci_1",
            subject = "General Science",
            title = "Newton's Three Laws of Motion",
            summary = "Understand inertia, force, and action-reaction pairs.",
            content = "Sir Isaac Newton's three laws explain how everyday objects move:\n\n1. Inertia: An object stays at rest or constant velocity unless acted on by a net external force.\n2. F = m × a: Force equals mass times acceleration. Heavier objects need more force to accelerate equally.\n3. Action-Reaction: For every action force, there is an equal and opposite reaction force (like a rocket pushing exhaust down to rise up).",
            practicePrompt = "According to F = m × a, how much force accelerates a 4 kg object at 5 m/s²?",
            practiceAnswer = "20",
            explanation = "F = 4 kg × 5 m/s² = 20 Newtons (20 N).",
            difficulty = "BEGINNER",
            durationMinutes = 6,
            xpReward = 55,
            published = true,
            orderIndex = 1
        ),
        Lesson(
            id = "lesson_sci_2",
            subject = "General Science",
            title = "Inside the Atom: Protons, Neutrons & Electrons",
            summary = "Discover the building blocks behind chemistry and electricity.",
            content = "Every chemical element is built from three subatomic particles:\n\n• Protons (+1 charge): Located in the nucleus; their count defines the element's atomic number.\n• Neutrons (0 charge): Stabilize the nucleus alongside protons.\n• Electrons (−1 charge): Orbit the nucleus in energy shells and drive chemical bonding and electric currents.\n\nA neutral atom always has an equal number of protons and electrons.",
            practicePrompt = "Which particle determines an element's atomic number?",
            practiceAnswer = "proton",
            explanation = "The number of protons in the nucleus uniquely identifies every element on the periodic table.",
            difficulty = "INTERMEDIATE",
            durationMinutes = 6,
            xpReward = 60,
            published = true,
            orderIndex = 2
        ),
        // Geography
        Lesson(
            id = "lesson_geo_1",
            subject = "Geography",
            title = "Earth's Continents, Oceans & Hemispheres",
            summary = "Navigate global landmarks and coordinate lines.",
            content = "Earth's surface is divided into 7 continents (Asia, Africa, North America, South America, Antarctica, Europe, Oceania) and 5 major oceans (Pacific, Atlantic, Indian, Southern, Arctic).\n\n• The Equator (0° latitude) divides North and South hemispheres.\n• The Prime Meridian (0° longitude) passes through Greenwich, dividing East and West.\n• The Pacific Ocean alone covers more area than all landmasses combined!",
            practicePrompt = "Which is the largest ocean on Earth?",
            practiceAnswer = "Pacific",
            explanation = "The Pacific Ocean spans over 165 million square kilometers—Earth's largest and deepest ocean.",
            difficulty = "BEGINNER",
            durationMinutes = 5,
            xpReward = 50,
            published = true,
            orderIndex = 1
        ),
        Lesson(
            id = "lesson_geo_2",
            subject = "Geography",
            title = "African & World Capitals Spotlight",
            summary = "Key capitals, rivers, and trade corridors across continents.",
            content = "Capitals often sit along strategic rivers, coasts, or crossroads:\n\n• Nigeria — Abuja (planned central capital, replacing coastal Lagos in 1991).\n• Kenya — Nairobi (major East African tech and innovation hub).\n• Egypt — Cairo (anchored near the Nile Delta).\n• Japan — Tokyo (one of the world's largest metropolitan economies).\n• Brazil — Brasília (purpose-built inland capital).\n• Canada — Ottawa (located on the Ottawa River).",
            practicePrompt = "What is the capital city of Kenya?",
            practiceAnswer = "Nairobi",
            explanation = "Nairobi is the capital and largest city of Kenya, nicknamed the 'Green City in the Sun'.",
            difficulty = "INTERMEDIATE",
            durationMinutes = 6,
            xpReward = 55,
            published = true,
            orderIndex = 2
        ),
        // History
        Lesson(
            id = "lesson_his_1",
            subject = "History",
            title = "Great Ancient Civilizations & Innovations",
            summary = "From Mesopotamia and Egypt to Mali and the Silk Road.",
            content = "Early civilizations created the foundations of modern society:\n\n• Mesopotamia: Early cuneiform writing, wheeled transport, and legal codes.\n• Ancient Egypt: Geometry, medicine, monumental architecture, and papyrus.\n• Mali Empire (West Africa): Timbuktu grew into a legendary center of scholarship, libraries, and astronomy under Mansa Musa.\n• Silk Road: Connected Asia, Africa, and Europe with trade in silk, paper, compasses, and ideas.",
            practicePrompt = "Which famous city in the Mali Empire was known for its ancient libraries and universities?",
            practiceAnswer = "Timbuktu",
            explanation = "Timbuktu flourished in the 14th–16th centuries as a global hub of Islamic scholarship and trade.",
            difficulty = "BEGINNER",
            durationMinutes = 6,
            xpReward = 55,
            published = true,
            orderIndex = 1
        ),
        Lesson(
            id = "lesson_his_2",
            subject = "History",
            title = "The Printing Press to the Internet",
            summary = "How communication revolutions reshaped human progress.",
            content = "Three leaps accelerated how humanity shares knowledge:\n\n1. Gutenberg's Printing Press (1440): Books became affordable, fueling science and literacy.\n2. The Telegraph & Telephone (1800s): Messages crossed continents in seconds instead of months.\n3. The World Wide Web (1989–1991): Tim Berners-Lee created HTTP, HTML, and URLs, uniting billions of people in real time.",
            practicePrompt = "Who invented the movable-type printing press in Europe around 1440?",
            practiceAnswer = "Gutenberg",
            explanation = "Johannes Gutenberg revolutionized Europe with his mechanical movable-type printing press.",
            difficulty = "INTERMEDIATE",
            durationMinutes = 6,
            xpReward = 60,
            published = true,
            orderIndex = 2
        ),
        // Basic Programming
        Lesson(
            id = "lesson_prog_1",
            subject = "Basic Programming",
            title = "Variables, Types & Conditional Logic",
            summary = "Write your first clean decision-making program blocks.",
            content = "Every program stores data and makes decisions:\n\nval playerName = \"Hamza\"   // String\nval score = 120            // Int\nval passed = score >= 100  // Boolean\n\nUsing if/else:\nif (score >= 100) {\n    println(\"Level Up!\")\n} else {\n    println(\"Keep Practicing!\")\n}\n\nPrefer immutable `val` by default and only use `var` when a value genuinely needs to change.",
            practicePrompt = "Which Kotlin keyword declares a read-only (immutable) variable?",
            practiceAnswer = "val",
            explanation = "`val` creates a read-only reference that cannot be reassigned, preventing accidental bugs.",
            difficulty = "BEGINNER",
            durationMinutes = 7,
            xpReward = 60,
            published = true,
            orderIndex = 1
        ),
        Lesson(
            id = "lesson_prog_2",
            subject = "Basic Programming",
            title = "Loops, Functions & Clean Decomposition",
            summary = "Eliminate repetition by structuring reusable functions.",
            content = "Functions package logic into named, testable blocks:\n\nfun bonusPoints(base: Int, streak: Int): Int {\n    return base + (streak * 10)\n}\n\nLoops repeat work cleanly:\nfor (round in 1..5) {\n    println(\"Starting round \$round\")\n}\n\nAlways aim for single-responsibility functions that do one clear task well.",
            practicePrompt = "What does bonusPoints(50, 3) return using the formula above?",
            practiceAnswer = "80",
            explanation = "50 + (3 × 10) = 50 + 30 = 80 points.",
            difficulty = "INTERMEDIATE",
            durationMinutes = 8,
            xpReward = 70,
            published = true,
            orderIndex = 2
        ),
        // Technology Education
        Lesson(
            id = "lesson_tech_1",
            subject = "Technology Education",
            title = "Cybersecurity Habits & Password Hygiene",
            summary = "Protect your digital accounts from phishing and breaches.",
            content = "Strong security starts with simple daily habits:\n\n• Use unique passphrases (12+ characters) for every service.\n• Turn on Two-Factor Authentication (2FA) or Passkeys.\n• Inspect sender domains before clicking urgent links (phishing defense).\n• Keep operating systems and apps patched.\n• Never share verification codes or private keys in messages.",
            practicePrompt = "What does the acronym 2FA stand for?",
            practiceAnswer = "Two-Factor Authentication",
            explanation = "Two-Factor Authentication requires two independent proofs of identity to protect your account.",
            difficulty = "BEGINNER",
            durationMinutes = 5,
            xpReward = 55,
            published = true,
            orderIndex = 1
        ),
        Lesson(
            id = "lesson_tech_2",
            subject = "Technology Education",
            title = "Cloud Computing & Modern APIs",
            summary = "How mobile apps sync securely with cloud databases.",
            content = "Cloud computing lets apps store data, run logic, and scale globally without owning physical servers:\n\n• Client App: Renders UI and captures user input.\n• API / SDK: Sends authenticated requests over encrypted HTTPS.\n• Cloud Database: Stores documents with security rules controlling who can read or write.\n• Real-time Sync: Pushes live updates like leaderboards and announcements instantly across devices.",
            practicePrompt = "Which secure protocol encrypts traffic between mobile apps and cloud APIs?",
            practiceAnswer = "HTTPS",
            explanation = "HTTPS wraps HTTP traffic in TLS encryption so credentials and data stay private in transit.",
            difficulty = "INTERMEDIATE",
            durationMinutes = 6,
            xpReward = 65,
            published = true,
            orderIndex = 2
        )
    )

    val quizQuestions: List<QuizQuestion> = listOf(
        // General Knowledge
        QuizQuestion("q_gk_1", "General Knowledge", "general_knowledge", "Which continent has the largest number of sovereign countries?", listOf("Asia", "Africa", "Europe", "South America"), 1, "Africa has 54 recognized sovereign nations, more than any other continent.", "EASY"),
        QuizQuestion("q_gk_2", "General Knowledge", "general_knowledge", "How many players are on a standard soccer (football) team on the pitch?", listOf("9", "10", "11", "12"), 2, "Each team fields 11 players, including the goalkeeper.", "EASY"),
        QuizQuestion("q_gk_3", "General Knowledge", "general_knowledge", "Which ancient wonder stood in the city of Alexandria, Egypt?", listOf("Colossus of Rhodes", "Hanging Gardens", "Lighthouse of Alexandria", "Statue of Zeus"), 2, "The Pharos (Lighthouse) of Alexandria guided sailors into the harbor for centuries.", "MEDIUM"),
        QuizQuestion("q_gk_4", "General Knowledge", "general_knowledge", "What is the hardest naturally occurring mineral on Earth?", listOf("Quartz", "Titanium", "Corundum", "Diamond"), 3, "Diamond ranks 10 on the Mohs hardness scale due to its rigid carbon lattice.", "EASY"),
        QuizQuestion("q_gk_5", "General Knowledge", "general_knowledge", "Which language has the most native speakers worldwide?", listOf("English", "Spanish", "Mandarin Chinese", "Hindi"), 2, "Mandarin Chinese has over 900 million native speakers.", "MEDIUM"),
        QuizQuestion("q_gk_6", "General Knowledge", "general_knowledge", "Who wrote the classic novel 'Things Fall Apart'?", listOf("Wole Soyinka", "Chinua Achebe", "Chimamanda Adichie", "Ngũgĩ wa Thiong'o"), 1, "Chinua Achebe published 'Things Fall Apart' in 1958, a landmark of world literature.", "MEDIUM"),
        QuizQuestion("q_gk_7", "General Knowledge", "general_knowledge", "Which planet rotates on its side at roughly a 98-degree tilt?", listOf("Saturn", "Neptune", "Uranus", "Mars"), 2, "Uranus has an extreme axial tilt, effectively rolling around the Sun.", "HARD"),
        QuizQuestion("q_gk_8", "General Knowledge", "general_knowledge", "What does 'HTTP' stand for?", listOf("HyperText Transfer Protocol", "High Transmission Text Port", "Host Type Transfer Process", "Hyperlink Terminal Tool"), 0, "HTTP is the foundational protocol used to transfer web resources.", "EASY"),
        // Geography
        QuizQuestion("q_geo_1", "Geography", "geography_challenge", "What is the capital city of Nigeria?", listOf("Lagos", "Abuja", "Kano", "Ibadan"), 1, "Abuja became Nigeria's official capital in December 1991.", "EASY"),
        QuizQuestion("q_geo_2", "Geography", "geography_challenge", "Which river is the longest in Africa?", listOf("Congo", "Zambezi", "Niger", "Nile"), 3, "The Nile flows roughly 6,650 km north into the Mediterranean Sea.", "EASY"),
        QuizQuestion("q_geo_3", "Geography", "geography_challenge", "Which mountain range separates Europe and Asia?", listOf("Alps", "Andes", "Ural Mountains", "Rockies"), 2, "The Ural Mountains run north-to-south through western Russia.", "MEDIUM"),
        QuizQuestion("q_geo_4", "Geography", "geography_challenge", "What is the capital of Canada?", listOf("Toronto", "Vancouver", "Montreal", "Ottawa"), 3, "Ottawa serves as Canada's capital city in Ontario.", "EASY"),
        QuizQuestion("q_geo_5", "Geography", "geography_challenge", "Which desert is the largest hot desert on Earth?", listOf("Gobi", "Kalahari", "Sahara", "Arabian"), 2, "The Sahara covers roughly 9.2 million square kilometers across North Africa.", "EASY"),
        QuizQuestion("q_geo_6", "Geography", "geography_challenge", "Which country has the most natural lakes in the world?", listOf("Finland", "Canada", "Brazil", "Russia"), 1, "Canada holds over 60% of all lakes on Earth.", "HARD"),
        QuizQuestion("q_geo_7", "Geography", "geography_challenge", "Mount Kilimanjaro is located in which country?", listOf("Kenya", "Ethiopia", "Tanzania", "Uganda"), 2, "Kilimanjaro rises 5,895 meters in northeastern Tanzania.", "MEDIUM"),
        QuizQuestion("q_geo_8", "Geography", "geography_challenge", "Which straight connects the Mediterranean Sea to the Atlantic Ocean?", listOf("Bering Strait", "Strait of Gibraltar", "Strait of Hormuz", "Malacca Strait"), 1, "The Strait of Gibraltar separates southern Spain and northern Morocco.", "HARD"),
        // Science
        QuizQuestion("q_sci_1", "General Science", "science_quiz", "What is the chemical symbol for Gold?", listOf("Ag", "Gd", "Au", "Go"), 2, "Au comes from the Latin word 'aurum', meaning shining dawn.", "EASY"),
        QuizQuestion("q_sci_2", "General Science", "science_quiz", "Which gas makes up roughly 78% of Earth's atmosphere?", listOf("Oxygen", "Carbon Dioxide", "Nitrogen", "Argon"), 2, "Nitrogen is the most abundant gas in our atmosphere.", "EASY"),
        QuizQuestion("q_sci_3", "General Science", "science_quiz", "Which organelle is known as the powerhouse of the cell?", listOf("Ribosome", "Mitochondrion", "Golgi Body", "Nucleus"), 1, "Mitochondria generate most of the cell's supply of ATP energy.", "EASY"),
        QuizQuestion("q_sci_4", "General Science", "science_quiz", "Approximately how fast does light travel in a vacuum?", listOf("30,000 km/s", "150,000 km/s", "300,000 km/s", "1,000,000 km/s"), 2, "Light travels at approximately 299,792 km/s (about 300,000 km/s).", "MEDIUM"),
        QuizQuestion("q_sci_5", "General Science", "science_quiz", "What type of bond involves sharing pairs of electrons between atoms?", listOf("Ionic", "Covalent", "Metallic", "Hydrogen"), 1, "Covalent bonds form when atoms share valence electrons.", "MEDIUM"),
        QuizQuestion("q_sci_6", "General Science", "science_quiz", "Which blood cells carry oxygen throughout the human body?", listOf("Platelets", "White Blood Cells", "Red Blood Cells", "Plasma"), 2, "Red blood cells contain hemoglobin, which binds and transports oxygen.", "EASY"),
        QuizQuestion("q_sci_7", "General Science", "science_quiz", "What is the SI unit of electrical resistance?", listOf("Volt", "Ampere", "Ohm", "Watt"), 2, "Electrical resistance is measured in Ohms (Ω).", "HARD"),
        QuizQuestion("q_sci_8", "General Science", "science_quiz", "Which planet has the strongest surface gravity in our solar system?", listOf("Earth", "Saturn", "Jupiter", "Neptune"), 2, "Jupiter's massive size produces the highest surface gravity among planets.", "MEDIUM"),
        // English Vocabulary
        QuizQuestion("q_voc_1", "English Language", "english_vocabulary", "Choose the best synonym for 'METICULOUS':", listOf("Careless", "Thorough", "Rushed", "Loud"), 1, "Meticulous means showing great attention to detail and being very careful.", "EASY"),
        QuizQuestion("q_voc_2", "English Language", "english_vocabulary", "What does 'EPHEMERAL' mean?", listOf("Lasting forever", "Short-lived", "Extremely heavy", "Mysterious"), 1, "Something ephemeral lasts for only a brief moment.", "HARD"),
        QuizQuestion("q_voc_3", "English Language", "english_vocabulary", "Choose the antonym of 'SCARCE':", listOf("Rare", "Limited", "Abundant", "Fragile"), 2, "Abundant means existing in large quantities—the opposite of scarce.", "EASY"),
        QuizQuestion("q_voc_4", "English Language", "english_vocabulary", "Which word means 'able to adapt or be adapted to many functions'?", listOf("Versatile", "Rigid", "Obscure", "Hostile"), 0, "A versatile tool or learner handles many different tasks smoothly.", "EASY"),
        QuizQuestion("q_voc_5", "English Language", "english_vocabulary", "Choose the synonym for 'PRAGMATIC':", listOf("Idealistic", "Practical", "Careless", "Dramatic"), 1, "Pragmatic approaches solve problems practically rather than theoretically.", "MEDIUM"),
        QuizQuestion("q_voc_6", "English Language", "english_vocabulary", "What does 'AMBIGUOUS' mean?", listOf("Crystal clear", "Open to more than one interpretation", "Very fast", "Completely silent"), 1, "Ambiguous language leaves room for multiple meanings.", "MEDIUM"),
        QuizQuestion("q_voc_7", "English Language", "english_vocabulary", "Choose the best synonym for 'BENEVOLENT':", listOf("Kind and generous", "Strict and harsh", "Clever and sly", "Quiet and shy"), 0, "Benevolent describes well-meaning, charitable kindness.", "MEDIUM"),
        QuizQuestion("q_voc_8", "English Language", "english_vocabulary", "Which word describes an explanation that is clear and easy to understand?", listOf("Cryptic", "Lucid", "Tedious", "Erratic"), 1, "Lucid means shiningly clear in thought or expression.", "HARD"),
        // Lesson-subject bonus questions
        QuizQuestion("q_cs_1", "Computer Science", "lesson_quiz", "What is decimal 13 in 4-bit binary?", listOf("1011", "1101", "1110", "1001"), 1, "8 + 4 + 0 + 1 = 13, written as 1101.", "EASY"),
        QuizQuestion("q_cs_2", "Computer Science", "lesson_quiz", "How many bits are in 1 byte?", listOf("4", "8", "16", "32"), 1, "One byte consists of exactly 8 bits.", "EASY"),
        QuizQuestion("q_prog_1", "Basic Programming", "lesson_quiz", "Which loop checks its condition BEFORE executing the body?", listOf("do-while", "while", "repeat-until", "infinite"), 1, "A while loop evaluates the condition before entering each iteration.", "EASY"),
        QuizQuestion("q_prog_2", "Basic Programming", "lesson_quiz", "What keyword creates a read-only reference in Kotlin?", listOf("let", "const", "val", "def"), 2, "Use `val` for immutable references in Kotlin.", "EASY"),
        QuizQuestion("q_his_1", "History", "lesson_quiz", "Which Mali Empire ruler famously made a golden pilgrimage to Mecca in 1324?", listOf("Sundiata Keita", "Mansa Musa", "Askia Muhammad", "Shaka Zulu"), 1, "Mansa Musa's pilgrimage highlighted the immense wealth and scholarship of Mali.", "MEDIUM"),
        QuizQuestion("q_tech_1", "Technology Education", "lesson_quiz", "Which security layer encrypts data between an app and a cloud API?", listOf("FTP", "TLS/HTTPS", "SMTP", "DNS"), 1, "HTTPS uses TLS encryption to protect data in transit.", "EASY")
    )

    val competitions: List<Competition> = listOf(
        Competition(
            id = "comp_daily_math",
            title = "Daily Speed Math Sprint",
            description = "Score 100+ points in Mathematics Challenge to claim today's electric bonus.",
            gameKey = GameKeys.MATH,
            targetScore = 100,
            xpReward = 150,
            period = "DAILY",
            active = true
        ),
        Competition(
            id = "comp_weekly_scholar",
            title = "Weekly Science & Quiz Cup",
            description = "Hit 120+ points in Science Quiz or General Knowledge to rise on the weekly board.",
            gameKey = GameKeys.SCIENCE,
            targetScore = 120,
            xpReward = 250,
            period = "WEEKLY",
            active = true
        ),
        Competition(
            id = "comp_reflex_pro",
            title = "Lightning Reflex Challenge",
            description = "Score 150+ points in Reaction Speed Game by averaging under 320 ms!",
            gameKey = GameKeys.REACTION_SPEED,
            targetScore = 150,
            xpReward = 200,
            period = "WEEKLY",
            active = true
        )
    )

    val announcements: List<Announcement> = listOf(
        Announcement(
            id = "ann_welcome",
            title = "Welcome to Hamzyorn Play",
            message = "Play 10 skill-building games, master 8 educational subjects, and climb the global leaderboard. Built by HAMZYORN TECH.",
            category = "NEWS",
            pinned = true,
            authorName = "HAMZYORN TECH"
        ),
        Announcement(
            id = "ann_season1",
            title = "Season 1 Weekly Tournament Open",
            message = "Compete in Daily Speed Math and Weekly Science Cup to unlock bonus XP and rare badges.",
            category = "EVENT",
            pinned = false,
            authorName = "HAMZYORN TECH"
        )
    )

    val badges: List<BadgeDefinition> = listOf(
        BadgeDefinition("first_victory", "First Victory", "Complete your very first game on Hamzyorn Play.", 40, "trophy"),
        BadgeDefinition("math_whiz", "Math Whiz", "Score 100+ in Mathematics Challenge.", 75, "calculate"),
        BadgeDefinition("quiz_master", "Quiz Master", "Score 100+ in any Knowledge, Science, or Geography Quiz.", 75, "psychology"),
        BadgeDefinition("word_smith", "Word Smith", "Win a round of Word Guessing Game.", 60, "spellcheck"),
        BadgeDefinition("memory_pro", "Memory Pro", "Clear Memory Matching Game.", 70, "grid"),
        BadgeDefinition("puzzle_solver", "Puzzle Architect", "Solve the sliding Number Puzzle Game.", 90, "extension"),
        BadgeDefinition("speed_demon", "Speed Demon", "Complete Reaction Speed Game with 140+ score.", 80, "bolt"),
        BadgeDefinition("scholar", "Dedicated Scholar", "Complete 3 educational lessons.", 100, "school"),
        BadgeDefinition("level_3", "Rising Competitor", "Reach Player Level 3.", 100, "military"),
        BadgeDefinition("streak_5", "Arena Regular", "Play 5 total games across the platform.", 120, "flame"),
        BadgeDefinition("current_affairs_rookie", "News Watcher", "Complete your first Current Affairs Challenge.", 60, "public"),
        BadgeDefinition("nigeria_scholar", "Civic Scholar", "Score 100+ in Current Affairs Challenge.", 90, "school"),
        BadgeDefinition("world_observer", "Global Citizen", "Score 180+ in Current Affairs Challenge.", 120, "language")
    )

    val wordGuessEntries: List<Pair<String, String>> = listOf(
        "ALGORITHM" to "Step-by-step procedure for solving a problem",
        "KOTLIN" to "Modern programming language used for Android apps",
        "NEURON" to "Fundamental nerve cell in the brain",
        "GALAXY" to "Massive system of stars held together by gravity",
        "BROWSER" to "Software used to navigate the World Wide Web",
        "GRAVITY" to "Force pulling objects with mass toward each other",
        "COMPASS" to "Navigation tool pointing toward magnetic north",
        "CIRCUIT" to "Closed path allowing electric current to flow",
        "PYRAMID" to "Monumental geometric structure of ancient Egypt",
        "DATABASE" to "Organized system for storing and querying records",
        "VELOCITY" to "Speed in a specific direction",
        "EQUATOR" to "Imaginary circle dividing Northern and Southern hemispheres",
        "SYNONYM" to "Word with the same or nearly same meaning",
        "MOLECULE" to "Group of atoms bonded together"
    )

    data class BrainPuzzleItem(
        val prompt: String,
        val options: List<String>,
        val correctIndex: Int,
        val explanation: String,
        val difficulty: GameDifficulty
    )

    val brainPuzzles: List<BrainPuzzleItem> = listOf(
        BrainPuzzleItem("Complete the sequence: 2, 6, 12, 20, 30, ?", listOf("38", "40", "42", "44"), 2, "Differences increase by 2 each step: +4, +6, +8, +10, +12 → 42.", GameDifficulty.EASY),
        BrainPuzzleItem("Find the next number: 3, 6, 12, 24, ?", listOf("36", "42", "48", "54"), 2, "Each term doubles: 24 × 2 = 48.", GameDifficulty.EASY),
        BrainPuzzleItem("If 5 machines take 5 minutes to make 5 widgets, how long do 100 machines take to make 100 widgets?", listOf("5 min", "20 min", "50 min", "100 min"), 0, "Each machine makes 1 widget every 5 minutes, so 100 machines still finish in 5 minutes!", GameDifficulty.MEDIUM),
        BrainPuzzleItem("What comes next: 1, 1, 2, 3, 5, 8, 13, ?", listOf("18", "20", "21", "24"), 2, "Fibonacci sequence: 8 + 13 = 21.", GameDifficulty.EASY),
        BrainPuzzleItem("A bat and ball cost $1.10 together. The bat costs $1.00 more than the ball. How much is the ball?", listOf("$0.10", "$0.05", "$0.15", "$0.01"), 1, "Ball = $0.05, Bat = $1.05, Sum = $1.10!", GameDifficulty.MEDIUM),
        BrainPuzzleItem("Complete the pattern: 1, 4, 9, 16, 25, ?", listOf("30", "32", "36", "49"), 2, "These are perfect squares: 1², 2², 3², 4², 5², 6² = 36.", GameDifficulty.EASY),
        BrainPuzzleItem("Which letter completes the sequence: A, C, F, J, O, ?", listOf("T", "U", "V", "S"), 1, "Gaps increase: +2, +3, +4, +5, +6 → O(15)+6 = U(21).", GameDifficulty.HARD),
        BrainPuzzleItem("I speak without a mouth and hear without ears. I have no body, yet I come alive with wind. What am I?", listOf("Shadow", "Echo", "Cloud", "Clock"), 1, "An echo repeats sound waves reflected off surfaces.", GameDifficulty.MEDIUM),
        BrainPuzzleItem("Find the missing term: 81, 27, 9, 3, ?", listOf("0", "1", "2", "1.5"), 1, "Divide by 3 each step: 3 ÷ 3 = 1.", GameDifficulty.EASY),
        BrainPuzzleItem("Solve: 2, 5, 11, 23, 47, ?", listOf("91", "93", "95", "97"), 2, "Multiply by 2 and add 1 each step: 47 × 2 + 1 = 95.", GameDifficulty.HARD)
    )
}
