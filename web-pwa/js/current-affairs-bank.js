// Current Affairs Challenge — Verified Starter Bank & Pure Scoring/Freshness Helpers
// Zero fictional news or volatile office-holders: all starter entries are historical/institutional
// facts marked timeSensitive: false. Admin-added time-sensitive items are auto-flagged after 90 days.

export const CA_CONSTANTS = {
  CATEGORY_NIGERIA: 'Nigerian Current Affairs',
  CATEGORY_WORLD: 'World Current Affairs',
  CATEGORY_MIXED: 'Mixed (Nigeria & World)',
  SECONDS_PER_QUESTION: 30,
  OUTDATED_DAYS_THRESHOLD: 90,
  DAILY_CHALLENGE_COUNT: 10,
  DAILY_BONUS_POINTS: 50,
  DAILY_BONUS_XP: 50,
  GAME_MODES: [10, 20, 30],
  NIGERIAN_SUBCATEGORIES: [
    'Nigerian government and institutions',
    'Nigerian economy',
    'Education',
    'Science and technology',
    'Nigerian sports',
    'National events',
    'Geography and history'
  ],
  WORLD_SUBCATEGORIES: [
    'International politics and diplomacy',
    'World leaders and institutions',
    'Global economy',
    'International sports',
    'Science and technology',
    'Environment and climate',
    'International events'
  ]
};

export function subCategoriesForCa(category) {
  return category === CA_CONSTANTS.CATEGORY_NIGERIA
    ? CA_CONSTANTS.NIGERIAN_SUBCATEGORIES
    : CA_CONSTANTS.WORLD_SUBCATEGORIES;
}

export function todayIsoDate() {
  return new Date().toISOString().slice(0, 10);
}

export function isIsoDate(val) {
  return /^\d{4}-\d{2}-\d{2}$/.test(String(val || '').trim());
}

export function isCaOutdated(q, todayIso = todayIsoDate(), maxAgeDays = CA_CONSTANTS.OUTDATED_DAYS_THRESHOLD) {
  if (!q || !q.timeSensitive) return false;
  if (!isIsoDate(q.lastVerifiedDate) || !isIsoDate(todayIso)) return true;
  const verifiedMs = Date.parse(`${q.lastVerifiedDate}T00:00:00Z`);
  const todayMs = Date.parse(`${todayIso}T00:00:00Z`);
  if (!Number.isFinite(verifiedMs) || !Number.isFinite(todayMs)) return true;
  return Math.floor((todayMs - verifiedMs) / 86400000) > maxAgeDays;
}

export function calculateCaQuestionScore(correct, timeRemainingSeconds, newStreak) {
  if (!correct) return 0;
  const speedBonus = Math.max(0, Math.min(6, Math.floor(Number(timeRemainingSeconds) / 5)));
  const streakBonus = newStreak >= 3 ? 5 : 0;
  return 10 + speedBonus + streakBonus;
}

export function calculateCaFinalPoints(rawScore, multiplier, isDailyChallenge) {
  const scaled = Math.max(10, Math.floor(rawScore * multiplier));
  return isDailyChallenge ? scaled + CA_CONSTANTS.DAILY_BONUS_POINTS : scaled;
}

export function calculateCaFinalXp(rawScore, multiplier, isDailyChallenge) {
  const base = Math.max(25, Math.min(300, Math.floor((rawScore / 2.5) * multiplier)));
  return isDailyChallenge ? base + CA_CONSTANTS.DAILY_BONUS_XP : base;
}

function seededRandom(seedStr) {
  let h = 2166136261;
  for (let i = 0; i < seedStr.length; i += 1) {
    h ^= seedStr.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return () => {
    h += 0x6D2B79F5;
    let t = Math.imul(h ^ (h >>> 15), 1 | h);
    t ^= t + Math.imul(t ^ (t >>> 7), 61 | t);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function shuffleWith(list, randFn) {
  const arr = [...list];
  for (let i = arr.length - 1; i > 0; i -= 1) {
    const j = Math.floor(randFn() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}

export function selectCaQuestions(pool, { categoryFilter, difficulty, targetCount, isDailyChallenge, seedDateIso = todayIsoDate() }) {
  const pub = (pool || []).filter((q) => q.published !== false && Array.isArray(q.options) && q.options.length === 4);
  let filtered = pub;
  if (categoryFilter === CA_CONSTANTS.CATEGORY_NIGERIA || categoryFilter === CA_CONSTANTS.CATEGORY_WORLD) {
    const matched = pub.filter((q) => q.category === categoryFilter);
    if (matched.length) filtered = matched;
  }
  if (!filtered.length) return [];

  const randFn = isDailyChallenge ? seededRandom(seedDateIso) : Math.random;
  if (isDailyChallenge) {
    return shuffleWith(filtered, randFn).slice(0, CA_CONSTANTS.DAILY_CHALLENGE_COUNT);
  }
  const desired = Math.max(1, Math.min(30, Number(targetCount) || 10));
  const exact = shuffleWith(filtered.filter((q) => String(q.difficulty).toUpperCase() === String(difficulty).toUpperCase()), randFn);
  const rest = shuffleWith(filtered.filter((q) => String(q.difficulty).toUpperCase() !== String(difficulty).toUpperCase()), randFn);
  return [...exact, ...rest].slice(0, desired);
}

const VERIFIED = '2026-12-24';
const ng = (id, subCategory, difficulty, prompt, options, correctIndex, explanation, publicationDate, sourceName, sourceUrl) => ({
  id, prompt, options, correctIndex, explanation,
  category: CA_CONSTANTS.CATEGORY_NIGERIA,
  subCategory, difficulty, timeSensitive: false,
  publicationDate, lastVerifiedDate: VERIFIED, sourceName, sourceUrl, published: true
});
const wd = (id, subCategory, difficulty, prompt, options, correctIndex, explanation, publicationDate, sourceName, sourceUrl) => ({
  id, prompt, options, correctIndex, explanation,
  category: CA_CONSTANTS.CATEGORY_WORLD,
  subCategory, difficulty, timeSensitive: false,
  publicationDate, lastVerifiedDate: VERIFIED, sourceName, sourceUrl, published: true
});

export const CA_STARTER_BANK = [
  // Nigerian Current Affairs (30)
  ng('ca_ng_01', 'Nigerian government and institutions', 'EASY', 'How many states make up the Federal Republic of Nigeria (excluding the FCT)?', ['32', '36', '37', '38'], 1, 'Nigeria consists of 36 states plus the Federal Capital Territory (FCT), Abuja.', '1999-05-29', 'Constitution of Nigeria', 'https://www.nigeria.gov.ng'),
  ng('ca_ng_02', 'Nigerian government and institutions', 'EASY', 'Which body conducts federal and gubernatorial elections in Nigeria?', ['EFCC', 'INEC', 'CBN', 'NUC'], 1, 'The Independent National Electoral Commission (INEC) conducts elections in Nigeria.', '1999-05-29', 'INEC Nigeria', 'https://www.inecnigeria.org'),
  ng('ca_ng_03', 'Nigerian government and institutions', 'MEDIUM', 'How many Senators represent Nigeria\'s 36 states and the FCT in the Senate?', ['99', '108', '109', '120'], 2, 'Each of the 36 states elects 3 Senators (108) and the FCT elects 1 Senator, totaling 109.', '1999-05-29', 'National Assembly of Nigeria', 'https://www.nass.gov.ng'),
  ng('ca_ng_04', 'Nigerian government and institutions', 'MEDIUM', 'How many members sit in Nigeria\'s House of Representatives?', ['300', '350', '360', '400'], 2, 'Under the 1999 Constitution, the House of Representatives has 360 elected members.', '1999-05-29', 'National Assembly of Nigeria', 'https://www.nass.gov.ng'),
  ng('ca_ng_05', 'Nigerian government and institutions', 'HARD', 'In what year was Nigeria\'s Supreme Court established as the highest appellate court following republican status?', ['1954', '1960', '1963', '1979'], 2, 'Nigeria became a republic in October 1963, making the Supreme Court the final court.', '1963-10-01', 'Supreme Court of Nigeria', 'https://www.supremecourt.gov.ng'),
  ng('ca_ng_06', 'Nigerian economy', 'EASY', 'What is the official currency of Nigeria?', ['Cedi', 'Naira', 'Shilling', 'Rand'], 1, 'The Naira replaced the Nigerian pound on January 1, 1973.', '1973-01-01', 'Central Bank of Nigeria', 'https://www.cbn.gov.ng'),
  ng('ca_ng_07', 'Nigerian economy', 'MEDIUM', 'In which year was the Central Bank of Nigeria (CBN) established by statute?', ['1952', '1958', '1963', '1971'], 1, 'The CBN Act was enacted in 1958 and operations began on July 1, 1959.', '1958-03-17', 'Central Bank of Nigeria', 'https://www.cbn.gov.ng'),
  ng('ca_ng_08', 'Nigerian economy', 'MEDIUM', 'Which national oil and gas company was reorganized under the Petroleum Industry Act of 2021?', ['NNPC Limited', 'PHCN', 'NIMASA', 'NDIC'], 0, 'The PIA of 2021 transitioned NNPC into NNPC Limited.', '2021-08-16', 'NNPC Limited', 'https://www.nnpcgroup.com'),
  ng('ca_ng_09', 'Nigerian economy', 'HARD', 'In what year did Nigeria launch the eNaira, Africa\'s first central bank digital currency?', ['2019', '2020', '2021', '2023'], 2, 'The Central Bank of Nigeria launched the eNaira on October 25, 2021.', '2021-10-25', 'Central Bank of Nigeria', 'https://www.cbn.gov.ng'),
  ng('ca_ng_10', 'Education', 'EASY', 'Which agency oversees the Unified Tertiary Matriculation Examination (UTME) in Nigeria?', ['WAEC', 'NECO', 'JAMB', 'NUC'], 2, 'JAMB administers the UTME for tertiary admissions.', '1978-02-13', 'JAMB Nigeria', 'https://www.jamb.gov.ng'),
  ng('ca_ng_11', 'Education', 'MEDIUM', 'Which was the first university established in Nigeria (founded as a University College in 1948)?', ['University of Lagos', 'Ahmadu Bello University', 'University of Ibadan', 'University of Nigeria, Nsukka'], 2, 'University College Ibadan opened in 1948 and became independent in 1962.', '1948-01-18', 'University of Ibadan', 'https://www.ui.edu.ng'),
  ng('ca_ng_12', 'Education', 'MEDIUM', 'Which agency regulates and accredits universities across Nigeria?', ['NBTE', 'NUC', 'NCCE', 'UBEC'], 1, 'The National Universities Commission (NUC) accredits Nigerian university programmes.', '1962-11-01', 'NUC Nigeria', 'https://www.nuc.edu.ng'),
  ng('ca_ng_13', 'Education', 'HARD', 'Which institution is Nigeria\'s first indigenous university, established in 1960?', ['University of Ibadan', 'University of Nigeria, Nsukka', 'Obafemi Awolowo University', 'University of Benin'], 1, 'UNN opened on October 7, 1960.', '1960-10-07', 'University of Nigeria', 'https://www.unn.edu.ng'),
  ng('ca_ng_14', 'Science and technology', 'EASY', 'Which agency leads Nigeria\'s space research and satellite development programme?', ['NITDA', 'NASRDA', 'NCC', 'NIMET'], 1, 'NASRDA coordinates Nigeria\'s space programme.', '1999-05-05', 'NASRDA', 'https://www.nasrda.gov.ng'),
  ng('ca_ng_15', 'Science and technology', 'MEDIUM', 'In what year did Nigeria launch its first Earth observation satellite, NigeriaSat-1?', ['1999', '2003', '2007', '2011'], 1, 'NigeriaSat-1 launched on September 27, 2003.', '2003-09-27', 'NASRDA', 'https://www.nasrda.gov.ng'),
  ng('ca_ng_16', 'Science and technology', 'MEDIUM', 'Which agency regulates telecommunications services in Nigeria?', ['NBC', 'NCC', 'NITDA', 'CBN'], 1, 'The Nigerian Communications Commission (NCC) regulates telecom services.', '1992-11-24', 'NCC Nigeria', 'https://www.ncc.gov.ng'),
  ng('ca_ng_17', 'Science and technology', 'HARD', 'What was the name of Nigeria\'s first communications satellite launched in May 2007?', ['NigComSat-1', 'NigeriaSat-X', 'AfricaSat-1', 'NaijaLink-1'], 0, 'NigComSat-1 launched in 2007, followed by NigComSat-1R in 2011.', '2007-05-14', 'NIGCOMSAT', 'https://www.nigcomsat.gov.ng'),
  ng('ca_ng_18', 'Nigerian sports', 'EASY', 'What is the nickname of Nigeria\'s senior men\'s national football team?', ['Black Stars', 'Super Eagles', 'Indomitable Lions', 'Desert Foxes'], 1, 'Nigeria\'s senior men\'s team is known as the Super Eagles.', '1988-01-01', 'FIFA', 'https://www.fifa.com'),
  ng('ca_ng_19', 'Nigerian sports', 'MEDIUM', 'In which year did Nigeria win Olympic men\'s football gold in Atlanta?', ['1992', '1996', '2000', '2004'], 1, 'The Dream Team defeated Argentina 3–2 at Atlanta 1996.', '1996-08-03', 'Olympics.com', 'https://olympics.com'),
  ng('ca_ng_20', 'Nigerian sports', 'MEDIUM', 'How many times have Nigeria\'s Super Eagles won AFCON up to 2024?', ['2', '3', '4', '5'], 1, 'Nigeria won AFCON titles in 1980, 1994, and 2013.', '2013-02-10', 'CAF Online', 'https://www.cafonline.com'),
  ng('ca_ng_21', 'Nigerian sports', 'HARD', 'Who won Nigeria\'s first individual Olympic gold medal at the 1996 Atlanta Games?', ['Mary Onyali', 'Chioma Ajunwa', 'Falilat Ogunkoya', 'Sunday Bada'], 1, 'Chioma Ajunwa won women\'s long jump gold with 7.12m.', '1996-08-02', 'Olympics.com', 'https://olympics.com'),
  ng('ca_ng_22', 'National events', 'EASY', 'On what date is Nigeria\'s Independence Day celebrated each year?', ['May 29', 'June 12', 'October 1', 'December 25'], 2, 'Nigeria gained independence on October 1, 1960.', '1960-10-01', 'Federal Government of Nigeria', 'https://www.nigeria.gov.ng'),
  ng('ca_ng_23', 'National events', 'EASY', 'Which date is officially observed as Nigeria\'s Democracy Day since 2019?', ['May 29', 'June 12', 'October 1', 'January 15'], 1, 'Democracy Day moved to June 12 in 2018 to honor the 1993 election.', '2018-06-06', 'Federal Government of Nigeria', 'https://www.nigeria.gov.ng'),
  ng('ca_ng_24', 'National events', 'MEDIUM', 'In what year did Abuja officially replace Lagos as Nigeria\'s capital city?', ['1976', '1986', '1991', '1999'], 2, 'Abuja officially became capital on December 12, 1991.', '1991-12-12', 'FCDA Abuja', 'https://www.fcda.gov.ng'),
  ng('ca_ng_25', 'National events', 'HARD', 'In what year was the National Youth Service Corps (NYSC) established?', ['1967', '1970', '1973', '1979'], 2, 'NYSC was created on May 22, 1973.', '1973-05-22', 'NYSC Nigeria', 'https://www.nysc.gov.ng'),
  ng('ca_ng_26', 'Geography and history', 'EASY', 'Which two major rivers meet at Lokoja in Kogi State?', ['Niger and Ogun', 'Niger and Benue', 'Benue and Cross', 'Sokoto and Kaduna'], 1, 'River Niger and River Benue meet at Lokoja.', '1960-10-01', 'Britannica', 'https://www.britannica.com'),
  ng('ca_ng_27', 'Geography and history', 'EASY', 'What is the capital city of Kano State?', ['Zaria', 'Kano', 'Katsina', 'Dutse'], 1, 'Kano is the capital of Kano State.', '1967-05-27', 'Federal Government of Nigeria', 'https://www.nigeria.gov.ng'),
  ng('ca_ng_28', 'Geography and history', 'MEDIUM', 'In which year were the Northern and Southern Protectorates of Nigeria amalgamated?', ['1900', '1914', '1922', '1960'], 1, 'Sir Frederick Lugard oversaw amalgamation on January 1, 1914.', '1914-01-01', 'Britannica', 'https://www.britannica.com'),
  ng('ca_ng_29', 'Geography and history', 'MEDIUM', 'Which landmark is the highest natural point in Nigeria?', ['Zuma Rock', 'Chappal Waddi', 'Olumo Rock', 'Idanre Hills'], 1, 'Chappal Waddi in Taraba State reaches about 2,419 meters.', '2000-01-01', 'Britannica', 'https://www.britannica.com'),
  ng('ca_ng_30', 'Geography and history', 'HARD', 'Which Nigerian author won the 1986 Nobel Prize in Literature?', ['Chinua Achebe', 'Wole Soyinka', 'Ben Okri', 'Cyprian Ekwensi'], 1, 'Wole Soyinka became the first African Nobel laureate in Literature in 1986.', '1986-10-16', 'Nobel Prize', 'https://www.nobelprize.org'),

  // World Current Affairs (30)
  wd('ca_wd_01', 'International politics and diplomacy', 'EASY', 'In which city is the headquarters of the United Nations located?', ['Geneva', 'New York', 'Vienna', 'Brussels'], 1, 'The UN Headquarters is in New York City, USA.', '1945-10-24', 'United Nations', 'https://www.un.org'),
  wd('ca_wd_02', 'International politics and diplomacy', 'MEDIUM', 'How many permanent members sit on the United Nations Security Council?', ['3', '5', '7', '10'], 1, 'The P5 are China, France, Russia, the UK, and the USA.', '1945-10-24', 'United Nations', 'https://www.un.org'),
  wd('ca_wd_03', 'International politics and diplomacy', 'MEDIUM', 'In which city is the headquarters of the African Union (AU) located?', ['Abuja', 'Nairobi', 'Addis Ababa', 'Accra'], 2, 'The AU headquarters is in Addis Ababa, Ethiopia.', '2002-07-09', 'African Union', 'https://au.int'),
  wd('ca_wd_04', 'International politics and diplomacy', 'HARD', 'In which year was ECOWAS founded by the Treaty of Lagos?', ['1963', '1975', '1981', '1993'], 1, 'ECOWAS was founded on May 28, 1975.', '1975-05-28', 'ECOWAS', 'https://www.ecowas.int'),
  wd('ca_wd_05', 'International politics and diplomacy', 'HARD', 'In what city does the International Court of Justice (ICJ) hold its seat?', ['Geneva', 'The Hague', 'Strasbourg', 'Vienna'], 1, 'The ICJ sits at the Peace Palace in The Hague, Netherlands.', '1945-06-26', 'ICJ', 'https://www.icj-cij.org'),
  wd('ca_wd_06', 'World leaders and institutions', 'EASY', 'Which UN specialized agency coordinates international public health responses?', ['UNESCO', 'WHO', 'UNICEF', 'FAO'], 1, 'WHO leads global public health efforts from Geneva.', '1948-04-07', 'World Health Organization', 'https://www.who.int'),
  wd('ca_wd_07', 'World leaders and institutions', 'MEDIUM', 'Which institution promotes international monetary cooperation and exchange-rate stability?', ['WTO', 'IMF', 'NATO', 'IPCC'], 1, 'The International Monetary Fund (IMF) fosters global monetary cooperation.', '1944-07-22', 'IMF', 'https://www.imf.org'),
  wd('ca_wd_08', 'World leaders and institutions', 'MEDIUM', 'Which organization replaced GATT in 1995?', ['OECD', 'WTO', 'OPEC', 'G20'], 1, 'The World Trade Organization began operating on January 1, 1995.', '1995-01-01', 'WTO', 'https://www.wto.org'),
  wd('ca_wd_09', 'World leaders and institutions', 'HARD', 'Who became the first African woman appointed Director-General of the WTO in 2021?', ['Amina J. Mohammed', 'Ngozi Okonjo-Iweala', 'Ellen Johnson Sirleaf', 'Christine Lagarde'], 1, 'Dr. Ngozi Okonjo-Iweala took office on March 1, 2021.', '2021-03-01', 'WTO', 'https://www.wto.org'),
  wd('ca_wd_10', 'Global economy', 'EASY', 'Which group represents major petroleum-exporting nations coordinating oil policy?', ['OPEC', 'NATO', 'EU', 'ASEAN'], 0, 'OPEC was founded in Baghdad in 1960.', '1960-09-14', 'OPEC', 'https://www.opec.org'),
  wd('ca_wd_11', 'Global economy', 'MEDIUM', 'In what year did the Euro enter circulation as physical banknotes and coins?', ['1995', '1999', '2002', '2005'], 2, 'Physical Euro currency began circulating on January 1, 2002.', '2002-01-01', 'European Central Bank', 'https://www.ecb.europa.eu'),
  wd('ca_wd_12', 'Global economy', 'MEDIUM', 'What continental trade pact began trading in January 2021 across Africa?', ['NAFTA', 'AfCFTA', 'MERCOSUR', 'TPP'], 1, 'AfCFTA creates a single continental market for Africa.', '2021-01-01', 'AfCFTA', 'https://au-afcfta.org'),
  wd('ca_wd_13', 'Global economy', 'HARD', 'In what year was the G20 elevated to a leaders\' summit?', ['1999', '2004', '2008', '2012'], 2, 'The first G20 leaders\' summit took place in November 2008.', '2008-11-15', 'IMF', 'https://www.imf.org'),
  wd('ca_wd_14', 'International sports', 'EASY', 'Which country hosted the 2024 Summer Olympic Games?', ['Japan', 'France', 'United States', 'Brazil'], 1, 'Paris, France hosted the 2024 Summer Olympics.', '2024-07-26', 'Olympics.com', 'https://olympics.com'),
  wd('ca_wd_15', 'International sports', 'EASY', 'Which national team won the 2022 FIFA World Cup in Qatar?', ['France', 'Brazil', 'Argentina', 'Croatia'], 2, 'Argentina defeated France in the 2022 World Cup final.', '2022-12-18', 'FIFA', 'https://www.fifa.com'),
  wd('ca_wd_16', 'International sports', 'MEDIUM', 'Which city is scheduled to host the 2028 Summer Olympic Games?', ['London', 'Los Angeles', 'Brisbane', 'Madrid'], 1, 'Los Angeles will host the 2028 Summer Olympics.', '2017-09-13', 'Olympics.com', 'https://olympics.com'),
  wd('ca_wd_17', 'International sports', 'HARD', 'Which three nations are co-hosting the 2026 FIFA World Cup?', ['USA, Canada, Mexico', 'Spain, Portugal, Morocco', 'Brazil, Argentina, Chile', 'Germany, France, Italy'], 0, 'Canada, Mexico, and the United States jointly host the 2026 World Cup.', '2018-06-13', 'FIFA', 'https://www.fifa.com'),
  wd('ca_wd_18', 'Science and technology', 'EASY', 'Which space telescope launched in December 2021 observes primarily in infrared light?', ['Hubble', 'James Webb', 'Spitzer', 'Kepler'], 1, 'The James Webb Space Telescope launched on December 25, 2021.', '2021-12-25', 'NASA', 'https://science.nasa.gov'),
  wd('ca_wd_19', 'Science and technology', 'MEDIUM', 'In what year did the World Wide Web become publicly available outside CERN?', ['1983', '1991', '1996', '2000'], 1, 'The first public web page launched in August 1991.', '1991-08-06', 'CERN', 'https://home.cern'),
  wd('ca_wd_20', 'Science and technology', 'MEDIUM', 'Which mission placed the first humans on the Moon in July 1969?', ['Gemini 12', 'Apollo 11', 'Voyager 1', 'Artemis I'], 1, 'NASA\'s Apollo 11 landed humans on the Moon on July 20, 1969.', '1969-07-20', 'NASA', 'https://www.nasa.gov'),
  wd('ca_wd_21', 'Science and technology', 'HARD', 'Which organization announced the discovery of the Higgs boson in July 2012?', ['ESA', 'CERN', 'Fermilab', 'JAXA'], 1, 'CERN announced the discovery on July 4, 2012.', '2012-07-04', 'CERN', 'https://home.cern'),
  wd('ca_wd_22', 'Environment and climate', 'EASY', 'In which year was the landmark Paris Climate Agreement adopted?', ['2010', '2015', '2018', '2021'], 1, 'The Paris Agreement was adopted at COP21 in December 2015.', '2015-12-12', 'UNFCCC', 'https://unfccc.int'),
  wd('ca_wd_23', 'Environment and climate', 'MEDIUM', 'Which scientific body established by the UN and WMO assesses climate change science?', ['IPCC', 'IEA', 'WHO', 'IMO'], 0, 'The IPCC provides regular scientific assessments of climate change.', '1988-11-01', 'IPCC', 'https://www.ipcc.ch'),
  wd('ca_wd_24', 'Environment and climate', 'MEDIUM', 'What 1987 treaty phased out ozone-depleting substances like CFCs?', ['Kyoto Protocol', 'Montreal Protocol', 'Basel Convention', 'Stockholm Treaty'], 1, 'The Montreal Protocol protects the stratospheric ozone layer.', '1987-09-16', 'UNEP', 'https://www.unep.org'),
  wd('ca_wd_25', 'Environment and climate', 'HARD', 'Which country hosted the COP28 UN Climate Change Conference in late 2023?', ['Egypt', 'United Arab Emirates', 'Azerbaijan', 'United Kingdom'], 1, 'COP28 took place in Dubai, UAE, in late 2023.', '2023-12-13', 'UNFCCC', 'https://unfccc.int'),
  wd('ca_wd_26', 'Environment and climate', 'HARD', 'How many UN Sustainable Development Goals (SDGs) were adopted in 2015?', ['10', '15', '17', '20'], 2, 'UN Member States adopted 17 SDGs in September 2015.', '2015-09-25', 'United Nations', 'https://sdgs.un.org'),
  wd('ca_wd_27', 'International events', 'EASY', 'On what date is United Nations Day observed every year?', ['September 21', 'October 24', 'November 11', 'December 10'], 1, 'UN Day marks October 24, 1945.', '1945-10-24', 'United Nations', 'https://www.un.org'),
  wd('ca_wd_28', 'International events', 'MEDIUM', 'In what year did the Berlin Wall fall?', ['1985', '1989', '1991', '1994'], 1, 'The Berlin Wall fell on November 9, 1989.', '1989-11-09', 'Britannica', 'https://www.britannica.com'),
  wd('ca_wd_29', 'International events', 'MEDIUM', 'In what year was the Universal Declaration of Human Rights adopted?', ['1945', '1948', '1955', '1966'], 1, 'The UDHR was adopted on December 10, 1948.', '1948-12-10', 'United Nations', 'https://www.un.org'),
  wd('ca_wd_30', 'International events', 'HARD', 'In which year did WHO declare COVID-19 a global pandemic?', ['2019', '2020', '2021', '2022'], 1, 'WHO characterized COVID-19 as a pandemic on March 11, 2020.', '2020-03-11', 'WHO', 'https://www.who.int')
];
