/* ============================================================
   QUIZ ARENA - frontend logic (vanilla JavaScript, no frameworks)
   Java server generates quizzes and evaluates answers; this file
   handles screens, timer, review rendering, localStorage history
   and the AI-style forge animation.
   ============================================================ */
(function () {
  'use strict';

  // ---------------- Config (mirrors Java enums) ----------------
  var TARGET_QUIZZES = 10;
  var HISTORY_KEY = 'quizArena.history.v1';
  var LETTERS = ['A', 'B', 'C', 'D'];

  var TOPICS = {
    'core-java': { label: 'Core Java', tagline: 'Syntax, data types, strings & flow', icon: 'i-code' },
    'oop': { label: 'OOP Concepts', tagline: 'Classes, inheritance & polymorphism', icon: 'i-layers' },
    'collections': { label: 'Collections & Generics', tagline: 'Lists, maps, sets & type-safe code', icon: 'i-box' }
  };
  var DIFFICULTIES = {
    'easy': { label: 'Easy', secondsPerQuestion: 35, icon: 'i-clock' },
    'medium': { label: 'Medium', secondsPerQuestion: 30, icon: 'i-clock' },
    'hard': { label: 'Hard', secondsPerQuestion: 25, icon: 'i-flame' }
  };
  var RANKS = [
    { name: 'ROOKIE', min: 0, hint: 'Play your first round to start ranking up.' },
    { name: 'CONTENDER', min: 40, hint: 'Keep clearing rounds to sharpen your instincts.' },
    { name: 'CHALLENGER', min: 60, hint: 'You are finding your rhythm. Push for Elite.' },
    { name: 'ELITE', min: 75, hint: 'Strong form. One more level to reach Legend.' },
    { name: 'LEGEND', min: 90, hint: 'Top form. The arena is yours to command.' }
  ];
  var GRADE_COLORS = { A: '#34d399', B: '#22d3ee', C: '#c084fc', D: '#fbbf24', F: '#fb7185' };
  var GRADE_META = {
    A: { headline: 'Arena dominated.', sub: 'Outstanding round. Your Java fundamentals are razor sharp.' },
    B: { headline: 'Strong run, contender.', sub: 'A confident performance. Review the small misses and push for an A.' },
    C: { headline: 'Solid foundation.', sub: 'You have the basics. A little more practice will move you up the ranks.' },
    D: { headline: 'Close, but not quite.', sub: 'You cleared a few questions. Review the answers below and retry.' },
    F: { headline: 'The arena bites back.', sub: 'Every pro started here. Study the answer review, then run it back.' }
  };
  var CRUMBS = {
    dashboard: 'Dashboard <span>/</span> Overview',
    create: 'Quiz Forge <span>/</span> AI Generator',
    quiz: 'Arena <span>/</span> Live Round',
    result: 'Results <span>/</span> Round Summary',
    progress: 'Progress <span>/</span> Season Stats'
  };
  var VIEW_TO_NAV = { dashboard: 'dashboard', create: 'create', quiz: 'create', result: 'create', progress: 'progress' };

  // ---------------- App state ----------------
  var history = loadHistory();
  var currentView = 'dashboard';
  var forge = { topic: 'core-java', difficulty: 'easy' };
  var generating = false;
  var activeQuiz = null;
  var currentResult = null;
  var toastTimer = null;

  // ---------------- Tiny DOM + utility helpers ----------------
  function $(id) { return document.getElementById(id); }
  function $all(selector) { return Array.prototype.slice.call(document.querySelectorAll(selector)); }
  function icon(name) { return '<svg class="icon" aria-hidden="true"><use href="#' + name + '"></use></svg>'; }
  function escapeHtml(value) {
    return String(value == null ? '' : value).replace(/[&<>"']/g, function (ch) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[ch];
    });
  }
  function delay(ms) { return new Promise(function (resolve) { setTimeout(resolve, ms); }); }
  function clamp(value, min, max) { return Math.min(max, Math.max(min, value)); }

  function fmtPct(value) {
    var n = Number(value) || 0;
    var rounded = Math.round(n * 10) / 10;
    return (Math.abs(rounded - Math.round(rounded)) < 0.0001 ? String(Math.round(rounded)) : rounded.toFixed(1)) + '%';
  }
  function fmtPct2(value) { return (Number(value) || 0).toFixed(2) + '%'; }
  function fmtTime(totalSeconds) {
    var s = Math.max(0, Math.floor(totalSeconds));
    var m = Math.floor(s / 60);
    var sec = s % 60;
    return String(m).padStart(2, '0') + ':' + String(sec).padStart(2, '0');
  }
  function fmtDate(iso) {
    var d = new Date(iso);
    if (isNaN(d.getTime())) { return '—'; }
    return d.toLocaleDateString(undefined, { day: '2-digit', month: 'short' }) + ' · ' +
      d.toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' });
  }
  function gradeFromPct(pct) {
    if (pct >= 90) { return 'A'; }
    if (pct >= 75) { return 'B'; }
    if (pct >= 60) { return 'C'; }
    if (pct >= 40) { return 'D'; }
    return 'F';
  }
  function getRank(avg) {
    var rank = RANKS[0];
    RANKS.forEach(function (item) { if (avg >= item.min) { rank = item; } });
    return rank;
  }

  function showToast(message, type) {
    var toast = $('toast');
    toast.textContent = message;
    toast.className = 'toast is-visible' + (type === 'error' ? ' is-error' : type === 'success' ? ' is-success' : '');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toast.classList.remove('is-visible'); }, 3800);
  }

  function readJson(response) {
    return response.text().then(function (text) {
      var data = {};
      if (text) {
        try { data = JSON.parse(text); } catch (error) { throw new Error('The server returned an unexpected response.'); }
      }
      if (!response.ok) { throw new Error(data.error || 'Request failed. Please try again.'); }
      return data;
    });
  }

  // ---------------- localStorage history ----------------
  function isValidEntry(entry) {
    return entry && typeof entry === 'object' &&
      typeof entry.id === 'string' &&
      typeof entry.percentage === 'number' &&
      typeof entry.score === 'number' &&
      typeof entry.total === 'number' &&
      Array.isArray(entry.reviews);
  }
  function loadHistory() {
    try {
      var raw = localStorage.getItem(HISTORY_KEY);
      if (!raw) { return []; }
      var parsed = JSON.parse(raw);
      return Array.isArray(parsed) ? parsed.filter(isValidEntry) : [];
    } catch (error) {
      return [];
    }
  }
  function saveHistory() {
    try { localStorage.setItem(HISTORY_KEY, JSON.stringify(history.slice(0, 50))); } catch (error) { /* storage may be unavailable */ }
  }

  function getStats() {
    var total = history.length;
    var percentages = history.map(function (e) { return Number(e.percentage) || 0; });
    var sum = percentages.reduce(function (a, b) { return a + b; }, 0);
    var avg = total ? sum / total : 0;
    var best = total ? Math.max.apply(null, percentages) : 0;

    var bestEntry = null;
    history.forEach(function (entry) {
      if (!bestEntry || (Number(entry.percentage) || 0) > (Number(bestEntry.percentage) || 0)) { bestEntry = entry; }
    });

    var totalCorrect = 0;
    var totalQuestions = 0;
    history.forEach(function (entry) {
      totalCorrect += Number(entry.score) || 0;
      totalQuestions += Number(entry.total) || 0;
    });
    var accuracy = totalQuestions ? (totalCorrect * 100 / totalQuestions) : 0;

    var pending = Math.max(0, TARGET_QUIZZES - total);
    var progress = Math.min(100, (total / TARGET_QUIZZES) * 100);

    var topicMap = {};
    history.forEach(function (entry) {
      var key = entry.topicId || entry.topic || 'other';
      if (!topicMap[key]) { topicMap[key] = { label: entry.topic || key, sum: 0, count: 0 }; }
      topicMap[key].sum += Number(entry.percentage) || 0;
      topicMap[key].count += 1;
    });
    var strongest = null;
    Object.keys(topicMap).forEach(function (key) {
      var item = topicMap[key];
      var average = item.sum / item.count;
      if (!strongest || average > strongest.avg) {
        strongest = { label: item.label, avg: average, count: item.count };
      }
    });

    var streak = 0;
    for (var i = 0; i < history.length; i++) {
      if ((Number(history[i].percentage) || 0) >= 60) { streak++; } else { break; }
    }

    return {
      total: total, avg: avg, best: best, bestEntry: bestEntry,
      totalCorrect: totalCorrect, totalQuestions: totalQuestions, accuracy: accuracy,
      pending: pending, progress: progress, strongest: strongest, streak: streak
    };
  }

  // ---------------- Sidebar + view navigation ----------------
  function closeSidebar() { document.body.classList.remove('sidebar-open'); }

  function abandonActiveQuiz() {
    if (activeQuiz) {
      clearQuizTimer();
      activeQuiz = null;
    }
  }

  function requestNavigate(viewName) {
    if (viewName === currentView) { closeSidebar(); return; }
    if (currentView === 'quiz' && activeQuiz) {
      if (activeQuiz.submitting) {
        showToast('Scoring your round - please wait a moment.', 'error');
        closeSidebar();
        return;
      }
      if (!window.confirm('Leave the arena? Your current quiz progress will be lost.')) {
        closeSidebar();
        return;
      }
      abandonActiveQuiz();
    }
    showView(viewName);
  }

  function showView(viewName) {
    $all('.view').forEach(function (view) {
      view.classList.toggle('is-active', view.dataset.view === viewName);
    });
    var navTarget = VIEW_TO_NAV[viewName];
    $all('.nav-item').forEach(function (btn) {
      var isActive = btn.dataset.nav === navTarget;
      btn.classList.toggle('is-active', isActive);
      if (isActive) { btn.setAttribute('aria-current', 'page'); } else { btn.removeAttribute('aria-current'); }
    });
    $('pageCrumb').innerHTML = CRUMBS[viewName] || '';
    currentView = viewName;
    closeSidebar();
    window.scrollTo({ top: 0, behavior: 'smooth' });

    if (viewName === 'dashboard') { renderDashboard(); }
    if (viewName === 'create') { updateForgeUI(); }
    if (viewName === 'progress') { renderProgress(); }
  }

  // ---------------- Dashboard ----------------
  function updateSideProgress(stats) {
    $('sideProgressText').textContent = stats.total + ' / ' + TARGET_QUIZZES;
    $('sideProgressBar').style.width = stats.progress + '%';
  }

  function renderDashboard() {
    var stats = getStats();
    var rank = getRank(stats.avg);
    var circumference = 2 * Math.PI * 50;
    var ring = $('heroRing');
    ring.style.strokeDashoffset = String(circumference * (1 - clamp(stats.avg, 0, 100) / 100));
    ring.style.stroke = stats.total ? (GRADE_COLORS[gradeFromPct(stats.avg)] || '#22d3ee') : '#22d3ee';

    $('heroAvg').textContent = fmtPct(stats.avg);
    $('heroRank').textContent = rank.name;
    $('heroRankHint').textContent = rank.hint;
    $('heroRounds').textContent = stats.total;
    $('heroBest').textContent = stats.total ? fmtPct(stats.best) : '—';
    $('heroStreak').textContent = stats.streak;
    updateSideProgress(stats);

    var bestSub = stats.bestEntry
      ? 'Best round: ' + stats.bestEntry.score + '/' + stats.bestEntry.total + ' in ' + (stats.bestEntry.topic || 'Arena')
      : 'No rounds completed yet';
    var avgSub = stats.total
      ? 'Across ' + stats.total + ' completed round' + (stats.total === 1 ? '' : 's')
      : 'Complete a round to unlock';
    var progressSub = stats.pending === 0
      ? 'Season goal cleared! 0 rounds pending'
      : stats.pending + ' round' + (stats.pending === 1 ? '' : 's') + ' left in Season 01';

    $('dashboardStats').innerHTML =
      '<article class="stat-card cyan">' +
        '<div class="stat-top"><span class="stat-label">Total Quizzes Played</span><span class="stat-icon">' + icon('i-bolt') + '</span></div>' +
        '<div class="stat-value">' + stats.total + '</div>' +
        '<div class="stat-sub">' + (stats.total === 0 ? 'Your first round is waiting' : 'Lifetime arena attempts') + '</div>' +
      '</article>' +
      '<article class="stat-card amber">' +
        '<div class="stat-top"><span class="stat-label">Highest Score</span><span class="stat-icon">' + icon('i-trophy') + '</span></div>' +
        '<div class="stat-value">' + (stats.total ? fmtPct(stats.best) : '—') + '</div>' +
        '<div class="stat-sub">' + escapeHtml(bestSub) + '</div>' +
      '</article>' +
      '<article class="stat-card">' +
        '<div class="stat-top"><span class="stat-label">Average Score</span><span class="stat-icon">' + icon('i-chart') + '</span></div>' +
        '<div class="stat-value">' + (stats.total ? fmtPct(stats.avg) : '—') + '</div>' +
        '<div class="stat-sub">' + escapeHtml(avgSub) + '</div>' +
      '</article>' +
      '<article class="stat-card green">' +
        '<div class="stat-top"><span class="stat-label">Quiz Completion</span><span class="stat-icon">' + icon('i-target') + '</span></div>' +
        '<div class="stat-value">' + Math.round(stats.progress) + '<small>%</small></div>' +
        '<div class="progress-track"><div class="progress-fill" style="width:' + stats.progress + '%"></div></div>' +
        '<div class="stat-sub" style="margin-top:8px">' + escapeHtml(progressSub) + '</div>' +
      '</article>';
  }

  // ---------------- Quiz Forge (AI-style local generator) ----------------
  function setForgeConsole(lines) {
    $('forgeConsole').innerHTML = lines.map(function (line) {
      return '<div class="console-line">' + line + '</div>';
    }).join('');
  }

  function renderForgeConsole(topicId, difficultyId, isGenerating, stepIndex) {
    var topic = TOPICS[topicId];
    var diff = DIFFICULTIES[difficultyId];
    var prompt = '<span class="console-prompt">&gt;</span>';
    var lines = [
      prompt + '<span>arena-ai init <span class="console-accent">--offline</span></span>',
      prompt + '<span>topic = <span class="console-ok">' + escapeHtml(topic.label) + '</span></span>',
      prompt + '<span>difficulty = <span class="console-ok">' + escapeHtml(diff.label) + '</span> (' + diff.secondsPerQuestion + 's / question)</span>',
      prompt + '<span>question bank loaded: <span class="console-accent">45 curated questions</span></span>'
    ];

    if (!isGenerating) {
      lines.push(prompt + '<span>ready &mdash; 5 questions will be selected &amp; shuffled</span>');
      lines.push(prompt + '<span class="console-cursor"></span>');
      setForgeConsole(lines);
      return;
    }

    var steps = [
      'Analyzing topic and difficulty...',
      'Searching curated question bank...',
      'Selecting 5 questions and shuffling options...',
      'Balancing difficulty and timer...',
      'Finalizing your arena round...'
    ];
    var upto = Math.min(stepIndex, steps.length);
    for (var i = 0; i < upto; i++) {
      lines.push('<span class="console-ok">[ok]</span><span>' + steps[i] + '</span>');
    }
    if (upto < steps.length) {
      lines.push(prompt + '<span>' + steps[upto] + '<span class="console-cursor"></span></span>');
    } else {
      lines.push('<span class="console-ok">[ready]</span><span>Round locked. Entering the arena...</span>');
    }
    setForgeConsole(lines);
  }

  function updateForgeUI() {
    $all('.topic-option').forEach(function (btn) {
      var on = btn.dataset.topic === forge.topic;
      btn.classList.toggle('is-selected', on);
      btn.setAttribute('aria-checked', String(on));
    });
    $all('.difficulty-option').forEach(function (btn) {
      var on = btn.dataset.difficulty === forge.difficulty;
      btn.classList.toggle('is-selected', on);
      btn.setAttribute('aria-checked', String(on));
    });
    var topic = TOPICS[forge.topic];
    var diff = DIFFICULTIES[forge.difficulty];
    $('sumTopic').textContent = topic.label;
    $('sumDifficulty').textContent = diff.label;
    $('sumTimer').textContent = fmtTime(diff.secondsPerQuestion * 5);
    if (!generating) { renderForgeConsole(forge.topic, forge.difficulty, false, 0); }
  }

  function setGenerateButtonLoading(loading) {
    var btn = $('generateBtn');
    btn.disabled = loading;
    btn.classList.toggle('is-loading', loading);
    $('generateBtnText').textContent = loading ? 'Generating...' : 'Generate Quiz';
    var use = btn.querySelector('use');
    if (use) { use.setAttribute('href', loading ? '#i-refresh' : '#i-sparkles'); }
  }

  function showForgeError(message) {
    var box = $('forgeError');
    box.textContent = message;
    box.hidden = false;
  }

  function generateAndStartQuiz(topicId, difficultyId) {
    if (generating) { return; }
    if (!TOPICS[topicId] || !DIFFICULTIES[difficultyId]) {
      showToast('Please choose a valid topic and difficulty.', 'error');
      return;
    }

    abandonActiveQuiz();
    forge.topic = topicId;
    forge.difficulty = difficultyId;
    generating = true;
    $('forgeError').hidden = true;
    setGenerateButtonLoading(true);
    showView('create');

    var steps = 5;
    var chain = Promise.resolve();
    for (var i = 0; i <= steps; i++) {
      (function (step) {
        chain = chain.then(function () {
          renderForgeConsole(topicId, difficultyId, true, step);
          return step < steps ? delay(210) : Promise.resolve();
        });
      })(i);
    }

    chain.then(function () {
      var body = new URLSearchParams({ topic: topicId, difficulty: difficultyId });
      return fetch('/api/generate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
        body: body.toString()
      });
    }).then(readJson).then(function (data) {
      return delay(180).then(function () { return data; });
    }).then(function (data) {
      generating = false;
      setGenerateButtonLoading(false);
      startQuiz(data);
    }).catch(function (error) {
      generating = false;
      setGenerateButtonLoading(false);
      showForgeError('Could not generate a quiz: ' + (error.message || 'unknown error') +
        ' Make sure QuizArenaServer is running and try again.');
      updateForgeUI();
      showToast('Quiz generation failed. Check the Java server and try again.', 'error');
    });
  }

  // ---------------- Live quiz round ----------------
  var quizTimerId = null;

  function clearQuizTimer() {
    if (quizTimerId !== null) {
      clearInterval(quizTimerId);
      quizTimerId = null;
    }
  }

  function hideQuizValidation() {
    var box = $('quizValidation');
    if (box) { box.hidden = true; box.textContent = ''; }
  }

  function updateTimerUI() {
    if (!activeQuiz) { return; }
    var total = Math.max(1, activeQuiz.timeLimitSeconds);
    var remaining = Math.max(0, activeQuiz.remaining);
    $('timerValue').textContent = fmtTime(remaining);
    $('timerBar').style.width = clamp((remaining / total) * 100, 0, 100) + '%';
    var timer = $('quizTimer');
    timer.classList.toggle('is-warning', remaining <= 30 && remaining > 15);
    timer.classList.toggle('is-danger', remaining <= 15);
  }

  function startQuizTimer(seconds) {
    clearQuizTimer();
    if (!activeQuiz) { return; }
    activeQuiz.remaining = Math.max(1, Math.ceil(seconds));
    activeQuiz.deadline = Date.now() + activeQuiz.remaining * 1000;
    updateTimerUI();
    quizTimerId = setInterval(tickQuizTimer, 200);
  }

  function tickQuizTimer() {
    if (!activeQuiz || activeQuiz.submitting) { return; }
    var remaining = Math.max(0, Math.ceil((activeQuiz.deadline - Date.now()) / 1000));
    if (remaining !== activeQuiz.remaining) {
      activeQuiz.remaining = remaining;
      updateTimerUI();
    }
    if (remaining <= 0) {
      clearQuizTimer();
      showToast("Time's up! Submitting your answers...", 'error');
      submitQuiz(true);
    }
  }

  function renderQuiz() {
    var quiz = activeQuiz;
    if (!quiz) { return; }
    var total = quiz.questions.length;
    var index = quiz.index;
    var question = quiz.questions[index];
    var chosen = quiz.answers[index];
    var submitting = !!quiz.submitting;
    var answered = quiz.answers.filter(function (a) { return a > 0; }).length;

    $('quizTopicBadge').textContent = quiz.topic;
    $('quizDifficultyBadge').textContent = quiz.difficulty;
    $('quizProgressText').textContent = 'Question ' + (index + 1) + ' of ' + total;
    $('quizAnsweredText').textContent = answered + ' answered';
    $('quizProgressBar').style.width = ((index + 1) / total * 100) + '%';
    $('questionIndex').textContent = String(index + 1).padStart(2, '0');
    $('questionTotal').textContent = String(total).padStart(2, '0');
    $('questionText').textContent = question.text;

    $('optionsList').innerHTML = question.options.map(function (text, i) {
      var optionNumber = i + 1;
      var selected = chosen === optionNumber;
      return '<button type="button" class="option-btn' + (selected ? ' is-selected' : '') + '"' +
        ' data-option="' + optionNumber + '" role="radio" aria-checked="' + selected + '"' +
        (submitting ? ' disabled' : '') + '>' +
        '<span class="option-key">' + LETTERS[i] + '</span>' +
        '<span class="option-text">' + escapeHtml(text) + '</span>' +
        '<span class="option-mark">' + icon('i-check') + '</span>' +
      '</button>';
    }).join('');

    $('quizPalette').innerHTML = quiz.questions.map(function (_, i) {
      var cls = 'palette-btn' + (i === index ? ' is-current' : '') + (quiz.answers[i] > 0 ? ' is-answered' : '');
      return '<button type="button" class="' + cls + '" data-index="' + i + '"' +
        (submitting ? ' disabled' : '') + ' aria-label="Go to question ' + (i + 1) + '"' +
        (i === index ? ' aria-current="true"' : '') + '>' + (i + 1) + '</button>';
    }).join('');

    $('prevBtn').disabled = submitting || index === 0;
    $('nextBtn').disabled = submitting || index === total - 1;
    var submitBtn = $('submitBtn');
    submitBtn.disabled = submitting;
    submitBtn.classList.toggle('is-loading', submitting);
    submitBtn.innerHTML = icon(submitting ? 'i-refresh' : 'i-check') +
      ' <span id="submitBtnText">' + (submitting ? 'Scoring...' : 'Submit Quiz') + '</span>';

    updateTimerUI();
  }

  function selectOption(optionNumber) {
    if (!activeQuiz || activeQuiz.submitting) { return; }
    if (optionNumber < 1 || optionNumber > 4) { return; }
    activeQuiz.answers[activeQuiz.index] = optionNumber;
    hideQuizValidation();
    renderQuiz();
  }

  function moveQuiz(delta) {
    if (!activeQuiz || activeQuiz.submitting) { return; }
    var target = clamp(activeQuiz.index + delta, 0, activeQuiz.questions.length - 1);
    if (target === activeQuiz.index) { return; }
    activeQuiz.index = target;
    hideQuizValidation();
    renderQuiz();
  }

  function jumpToQuestion(index) {
    if (!activeQuiz || activeQuiz.submitting) { return; }
    if (index < 0 || index >= activeQuiz.questions.length) { return; }
    activeQuiz.index = index;
    hideQuizValidation();
    renderQuiz();
  }

  function submitQuiz(auto) {
    var quiz = activeQuiz;
    if (!quiz || quiz.submitting) { return; }

    var unanswered = [];
    quiz.answers.forEach(function (answer, i) { if (!(answer > 0)) { unanswered.push(i); } });

    // Input validation: a manual submit needs every question answered.
    if (!auto && unanswered.length > 0) {
      quiz.index = unanswered[0];
      renderQuiz();
      var alertBox = $('quizValidation');
      alertBox.textContent = 'Please answer every question before submitting. ' +
        unanswered.length + ' question' + (unanswered.length === 1 ? ' is' : 's are') +
        ' still unanswered - showing question ' + (unanswered[0] + 1) + '.';
      alertBox.hidden = false;
      return;
    }

    quiz.submitting = true;
    clearQuizTimer();
    hideQuizValidation();
    renderQuiz();

    var answers = quiz.answers.map(function (answer) { return answer > 0 ? answer : 0; }).join(',');
    var payload = new URLSearchParams({ quizId: quiz.quizId, student: 'Player One', answers: answers });

    fetch('/api/submit', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: payload.toString()
    }).then(readJson).then(function (result) {
      if (activeQuiz !== quiz) { return; }
      var remainingAtFinish = auto ? 0 : Math.max(0, Math.ceil((quiz.deadline - Date.now()) / 1000));
      var elapsed = Math.max(0, quiz.timeLimitSeconds - Math.min(quiz.timeLimitSeconds, remainingAtFinish));
      clearQuizTimer();
      activeQuiz = null;
      currentResult = result;
      recordResult(result, elapsed);
      renderResult();
      showView('result');
      showToast('Round complete! You scored ' + result.score + ' / ' + result.total + '.', 'success');
    }).catch(function (error) {
      if (activeQuiz !== quiz) { return; }
      quiz.submitting = false;
      var grace = Math.max(15, quiz.remaining || 0);
      quiz.remaining = grace;
      renderQuiz();
      var box = $('quizValidation');
      box.textContent = 'Could not submit your answers: ' + (error.message || 'network error') +
        '. Your answers are safe - check that QuizArenaServer is running and press Submit Quiz again.';
      box.hidden = false;
      startQuizTimer(grace);
      showToast('Submission failed. Check the server and try again.', 'error');
    });
  }

  function startQuiz(data) {
    if (!data || !Array.isArray(data.questions) || data.questions.length === 0) {
      showForgeError('The server returned an empty quiz. Please try again.');
      showToast('The generated quiz was empty. Please try again.', 'error');
      return;
    }
    clearQuizTimer();
    activeQuiz = {
      quizId: data.quizId,
      topicId: data.topicId,
      topic: data.topic,
      difficultyId: data.difficultyId,
      difficulty: data.difficulty,
      timeLimitSeconds: Number(data.timeLimitSeconds) || data.questions.length * 30,
      questions: data.questions,
      answers: data.questions.map(function () { return 0; }),
      index: 0,
      remaining: 0,
      deadline: Date.now(),
      submitting: false
    };
    currentResult = null;
    hideQuizValidation();
    showView('quiz');
    renderQuiz();
    startQuizTimer(activeQuiz.timeLimitSeconds);
    showToast('Round started: ' + activeQuiz.topic + ' (' + activeQuiz.difficulty + '). Good luck!', 'success');
  }

  // ---------------- Results ----------------
  function recordResult(result, elapsedSeconds) {
    var entry = {
      id: 'h-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 8),
      resultId: result.resultId,
      studentName: result.studentName,
      topicId: result.topicId,
      topic: result.topic,
      difficultyId: result.difficultyId,
      difficulty: result.difficulty,
      score: result.score,
      total: result.total,
      wrong: result.wrong,
      percentage: result.percentage,
      grade: result.grade,
      gradeDescription: result.gradeDescription,
      reviews: result.reviews || [],
      completedAt: new Date().toISOString(),
      elapsedSeconds: elapsedSeconds
    };
    history.unshift(entry);
    saveHistory();
    updateSideProgress(getStats());
  }

  function renderReviewCard(review, index) {
    var selected = Number(review.selected) || 0;
    var correct = Number(review.correct) || 0;
    var isCorrect = !!review.isCorrect;
    var unanswered = selected === 0;
    var statusPill;
    if (isCorrect) {
      statusPill = '<span class="pill pill-green">' + icon('i-check') + ' Correct</span>';
    } else if (unanswered) {
      statusPill = '<span class="pill pill-amber">' + icon('i-clock') + ' Unanswered</span>';
    } else {
      statusPill = '<span class="pill pill-red">' + icon('i-x') + ' Incorrect</span>';
    }

    var optionsHtml = (review.options || []).map(function (text, i) {
      var optionNumber = i + 1;
      var isAnswer = optionNumber === correct;
      var isWrongPick = optionNumber === selected && !isCorrect;
      var cls = 'review-option' + (isAnswer ? ' is-answer' : '') + (isWrongPick ? ' is-wrong' : '');
      var tag = '';
      if (isAnswer) {
        tag = '<span class="tag">' + (optionNumber === selected ? 'Your answer' : 'Correct answer') + '</span>';
      } else if (isWrongPick) {
        tag = '<span class="tag">Your answer</span>';
      }
      return '<div class="' + cls + '">' +
        '<span class="review-option-key">' + LETTERS[i] + '</span>' +
        '<span class="review-option-text">' + escapeHtml(text) + '</span>' + tag +
      '</div>';
    }).join('');

    var yours = unanswered ? 'Not answered' : (review.selectedText || '');
    var correctLetter = correct >= 1 && correct <= 4 ? LETTERS[correct - 1] + '. ' : '';
    var cardClass = isCorrect ? 'is-correct' : (unanswered ? 'is-unanswered' : 'is-wrong');

    return '<article class="panel review-card ' + cardClass + '">' +
      '<div class="review-head">' +
        '<div class="review-title"><span class="review-num">' + String(index + 1).padStart(2, '0') + '</span>' + statusPill + '</div>' +
        '<span class="review-points">' + (isCorrect ? '+1 pt' : '0 pt') + '</span>' +
      '</div>' +
      '<h3 class="review-question">' + escapeHtml(review.question || '') + '</h3>' +
      '<div class="review-options">' + optionsHtml + '</div>' +
      '<div class="review-foot">' +
        '<span>Your answer: <strong>' + escapeHtml(yours) + '</strong></span>' +
        '<span>Correct answer: <strong>' + escapeHtml(correctLetter + (review.correctText || '')) + '</strong></span>' +
      '</div>' +
    '</article>';
  }

  function renderResult() {
    var result = currentResult;
    if (!result) { $('resultContent').innerHTML = ''; return; }

    var pct = Number(result.percentage) || 0;
    var score = Number(result.score) || 0;
    var total = Number(result.total) || 0;
    var wrong = Number(result.wrong);
    if (isNaN(wrong)) { wrong = Math.max(0, total - score); }
    var grade = result.grade || gradeFromPct(pct);
    var gradeDesc = result.gradeDescription || '';
    var color = GRADE_COLORS[grade] || '#22d3ee';
    var copy = GRADE_META[grade] || GRADE_META.F;
    var circumference = 2 * Math.PI * 50;
    var offset = circumference * (1 - clamp(pct, 0, 100) / 100);
    var reviews = Array.isArray(result.reviews) ? result.reviews : [];
    var unanswered = reviews.filter(function (r) { return (Number(r.selected) || 0) === 0; }).length;
    var gradePillClass = { A: 'pill-green', B: 'pill-cyan', C: 'pill-violet', D: 'pill-amber', F: 'pill-red' }[grade] || 'pill-cyan';

    var html =
      '<div class="panel result-hero">' +
        '<div class="result-copy">' +
          '<div class="eyebrow"><span class="eyebrow-line"></span> Round Complete</div>' +
          '<h2>' + escapeHtml(copy.headline) + '</h2>' +
          '<p class="result-sub">' + escapeHtml(copy.sub) + '</p>' +
          '<div class="result-tags">' +
            '<span class="pill pill-violet">' + escapeHtml(result.topic || 'Arena') + '</span>' +
            '<span class="pill pill-cyan">' + escapeHtml(result.difficulty || 'Round') + '</span>' +
            '<span class="pill ' + gradePillClass + '">Grade ' + escapeHtml(grade) + (gradeDesc ? ' &middot; ' + escapeHtml(gradeDesc) : '') + '</span>' +
          '</div>' +
          '<div class="result-actions">' +
            '<button type="button" class="btn btn-primary" data-action="retry">' + icon('i-refresh') + ' Retry Quiz</button>' +
            '<button type="button" class="btn btn-ghost" data-go="create">' + icon('i-sparkles') + ' New Challenge</button>' +
            '<button type="button" class="btn btn-ghost" data-go="progress">' + icon('i-chart') + ' View Progress</button>' +
          '</div>' +
        '</div>' +
        '<div class="result-score">' +
          '<div class="ring-wrap ring-wrap-lg">' +
            '<svg class="ring" viewBox="0 0 120 120" aria-hidden="true">' +
              '<circle class="ring-track" cx="60" cy="60" r="50"></circle>' +
              '<circle class="ring-fill" cx="60" cy="60" r="50" style="stroke:' + color + ';stroke-dashoffset:' + offset.toFixed(2) + '"></circle>' +
            '</svg>' +
            '<div class="ring-center"><strong>' + fmtPct(pct) + '</strong><span>SCORE</span></div>' +
          '</div>' +
          '<div class="result-score-line"><strong>' + score + ' / ' + total + '</strong><span>correct</span></div>' +
          '<div class="result-grade">GRADE <b>' + escapeHtml(grade) + '</b>' + (gradeDesc ? ' &middot; ' + escapeHtml(gradeDesc) : '') + '</div>' +
        '</div>' +
      '</div>' +

      '<div class="stats-grid result-stats">' +
        '<article class="stat-card cyan">' +
          '<div class="stat-top"><span class="stat-label">Total Score</span><span class="stat-icon">' + icon('i-trophy') + '</span></div>' +
          '<div class="stat-value">' + score + '<small> / ' + total + '</small></div>' +
          '<div class="stat-sub">Points earned this round</div>' +
        '</article>' +
        '<article class="stat-card green">' +
          '<div class="stat-top"><span class="stat-label">Correct Answers</span><span class="stat-icon">' + icon('i-check') + '</span></div>' +
          '<div class="stat-value">' + score + '</div>' +
          '<div class="stat-sub">Out of ' + total + ' question' + (total === 1 ? '' : 's') + '</div>' +
        '</article>' +
        '<article class="stat-card amber">' +
          '<div class="stat-top"><span class="stat-label">Incorrect Answers</span><span class="stat-icon">' + icon('i-x') + '</span></div>' +
          '<div class="stat-value">' + wrong + '</div>' +
          '<div class="stat-sub">' + (unanswered > 0 ? 'Includes ' + unanswered + ' unanswered' : 'No unanswered questions') + '</div>' +
        '</article>' +
        '<article class="stat-card">' +
          '<div class="stat-top"><span class="stat-label">Percentage</span><span class="stat-icon">' + icon('i-target') + '</span></div>' +
          '<div class="stat-value">' + fmtPct(pct) + '</div>' +
          '<div class="stat-sub">Grade ' + escapeHtml(grade) + (gradeDesc ? ' &middot; ' + escapeHtml(gradeDesc) : '') + '</div>' +
        '</article>' +
      '</div>' +

      '<div class="section-head">' +
        '<div><div class="eyebrow">Answer Review</div><h2>Question by question</h2></div>' +
        '<span class="section-note">' + score + ' correct &middot; ' + wrong + ' incorrect</span>' +
      '</div>' +
      '<div class="review-list">' +
        (reviews.length ? reviews.map(renderReviewCard).join('') : '<div class="panel history-empty"><p>No answer review is stored for this round.</p></div>') +
      '</div>';

    $('resultContent').innerHTML = html;
  }

  // ---------------- Progress + history ----------------
  function perfItem(label, value, sub) {
    return '<div class="perf-item"><small>' + escapeHtml(label) + '</small><strong>' + escapeHtml(value) +
      '</strong><span>' + escapeHtml(sub) + '</span></div>';
  }

  function seasonMilestone(target, label, total) {
    var reached = total >= target;
    return '<div class="milestone' + (reached ? ' is-reached' : '') + '">' +
      '<span class="milestone-dot">' + (reached ? icon('i-check') : target) + '</span>' +
      '<div><strong>' + escapeHtml(label) + '</strong><small>' + target + ' round' + (target === 1 ? '' : 's') + '</small></div>' +
    '</div>';
  }

  function renderProgress() {
    var stats = getStats();
    var rank = getRank(stats.avg);
    var strongestName = stats.strongest ? stats.strongest.label : 'No rounds yet';
    var strongestSub = stats.strongest
      ? fmtPct(stats.strongest.avg) + ' average across ' + stats.strongest.count + ' round' + (stats.strongest.count === 1 ? '' : 's')
      : 'Play a round to unlock this stat';
    var bestSub = stats.total ? fmtPct(stats.avg) + ' average across all attempts' : 'Complete a round to unlock';

    var html = '<div class="stats-grid">' +
      '<article class="stat-card cyan">' +
        '<div class="stat-top"><span class="stat-label">Completed Quizzes</span><span class="stat-icon">' + icon('i-check') + '</span></div>' +
        '<div class="stat-value">' + stats.total + '</div>' +
        '<div class="stat-sub">Rounds saved in your history</div>' +
      '</article>' +
      '<article class="stat-card amber">' +
        '<div class="stat-top"><span class="stat-label">Pending Quizzes</span><span class="stat-icon">' + icon('i-clock') + '</span></div>' +
        '<div class="stat-value">' + stats.pending + '</div>' +
        '<div class="stat-sub">' + (stats.pending === 0 ? 'Season 01 goal cleared' : 'Left in the 10-round season') + '</div>' +
      '</article>' +
      '<article class="stat-card">' +
        '<div class="stat-top"><span class="stat-label">Average Score</span><span class="stat-icon">' + icon('i-chart') + '</span></div>' +
        '<div class="stat-value">' + (stats.total ? fmtPct(stats.avg) : '&mdash;') + '</div>' +
        '<div class="stat-sub">' + escapeHtml(bestSub) + '</div>' +
      '</article>' +
      '<article class="stat-card green">' +
        '<div class="stat-top"><span class="stat-label">Highest Score</span><span class="stat-icon">' + icon('i-trophy') + '</span></div>' +
        '<div class="stat-value">' + (stats.total ? fmtPct(stats.best) : '&mdash;') + '</div>' +
        '<div class="stat-sub">' + (stats.bestEntry ? escapeHtml('Best round in ' + (stats.bestEntry.topic || 'the arena')) : 'No rounds completed yet') + '</div>' +
      '</article>' +
    '</div>' +

    '<div class="progress-layout">' +
      '<section class="panel goal-panel">' +
        '<div class="panel-title-row">' +
          '<div><div class="eyebrow">Season 01</div><h3>Completion Goal</h3></div>' +
          '<div class="goal-big">' + stats.total + '<small> / ' + TARGET_QUIZZES + '</small></div>' +
        '</div>' +
        '<div class="progress-track progress-track-lg"><div class="progress-fill" style="width:' + stats.progress + '%"></div></div>' +
        '<div class="goal-legend"><span>Rounds completed</span><span>' + Math.round(stats.progress) + '% complete</span></div>' +
        '<div class="goal-legend" style="margin-top:14px"><span>' +
          (stats.pending === 0 ? 'Season goal cleared! You are a Quiz Arena regular.' : stats.pending + ' pending ' + (stats.pending === 1 ? 'quiz' : 'quizzes') + ' to clear Season 01') +
        '</span><span>' + stats.totalCorrect + ' / ' + stats.totalQuestions + ' correct</span></div>' +
        '<div class="milestones">' +
          seasonMilestone(1, 'Kickoff', stats.total) +
          seasonMilestone(5, 'Halfway', stats.total) +
          seasonMilestone(10, 'Season Clear', stats.total) +
        '</div>' +
      '</section>' +
      '<section class="panel perf-panel">' +
        '<div class="panel-title-row"><div><div class="eyebrow">Performance</div><h3>Simple Statistics</h3></div></div>' +
        '<div class="perf-grid">' +
          perfItem('Accuracy', fmtPct(stats.accuracy), stats.totalCorrect + ' of ' + stats.totalQuestions + ' questions correct') +
          perfItem('Strongest Topic', strongestName, strongestSub) +
          perfItem('Current Streak', String(stats.streak), 'rounds scoring 60% or higher in a row') +
          perfItem('Season Rank', rank.name, 'Based on average score ' + fmtPct(stats.avg)) +
        '</div>' +
      '</section>' +
    '</div>';

    var historyHtml;
    if (!history.length) {
      historyHtml = '<div class="history-empty">' +
        '<div class="empty-icon">' + icon('i-list') + '</div>' +
        '<h3>No rounds in your history yet</h3>' +
        '<p>Complete a quiz and it will appear here with its score, grade and a full answer review you can reopen any time.</p>' +
        '<button type="button" class="btn btn-primary" data-go="create">' + icon('i-sparkles') + ' Open Quiz Forge</button>' +
      '</div>';
    } else {
      var rows = history.map(function (entry) {
        var pct = Number(entry.percentage) || 0;
        var entryGrade = entry.grade || gradeFromPct(pct);
        var topicLabel = entry.topic || (TOPICS[entry.topicId] ? TOPICS[entry.topicId].label : 'Unknown');
        var diffLabel = entry.difficulty || (DIFFICULTIES[entry.difficultyId] ? DIFFICULTIES[entry.difficultyId].label : 'Unknown');
        var roundLabel = entry.resultId ? '#' + entry.resultId : 'Local';
        var entryScore = Number(entry.score) || 0;
        var entryTotal = Number(entry.total) || 0;
        var entryWrong = Number(entry.wrong);
        if (isNaN(entryWrong)) { entryWrong = Math.max(0, entryTotal - entryScore); }
        return '<tr>' +
          '<td class="round-id">' + escapeHtml(roundLabel) + '</td>' +
          '<td class="date-cell">' + escapeHtml(fmtDate(entry.completedAt)) + '</td>' +
          '<td>' + escapeHtml(topicLabel) + '</td>' +
          '<td><span class="pill pill-cyan">' + escapeHtml(diffLabel) + '</span></td>' +
          '<td class="score-cell"><strong>' + entryScore + ' / ' + entryTotal + '</strong><small>' + entryWrong + ' incorrect</small></td>' +
          '<td class="pct-cell">' + fmtPct(pct) + '</td>' +
          '<td><span class="grade-badge grade-' + escapeHtml(entryGrade) + '">' + escapeHtml(entryGrade) + '</span></td>' +
          '<td><button type="button" class="btn btn-ghost btn-sm" data-review-id="' + escapeHtml(entry.id) + '">Review</button></td>' +
        '</tr>';
      }).join('');
      historyHtml = '<div class="table-wrap"><table class="history-table">' +
        '<thead><tr><th>Round</th><th>Date</th><th>Topic</th><th>Difficulty</th><th>Score</th><th>Percentage</th><th>Grade</th><th></th></tr></thead>' +
        '<tbody>' + rows + '</tbody>' +
      '</table></div>';
    }

    html += '<section class="panel history-panel" style="margin-top:18px">' +
      '<div class="panel-title-row" style="padding:20px 22px 0">' +
        '<div><div class="eyebrow">Recent Rounds</div><h3>Quiz History</h3></div>' +
        '<span class="pill pill-violet">' + history.length + ' recorded</span>' +
      '</div>' + historyHtml +
    '</section>';

    $('progressContent').innerHTML = html;
  }

  function reviewHistoryEntry(id) {
    var found = null;
    for (var i = 0; i < history.length; i++) {
      if (history[i].id === id) { found = history[i]; break; }
    }
    if (!found) {
      showToast('That saved round could not be found.', 'error');
      return;
    }
    currentResult = found;
    renderResult();
    showView('result');
  }

  function resetProgress() {
    if (!history.length) {
      showToast('There is no progress to reset yet.');
      return;
    }
    if (!window.confirm('Reset all Quiz Arena progress stored in this browser? This cannot be undone.')) { return; }
    history = [];
    saveHistory();
    updateSideProgress(getStats());
    renderProgress();
    showToast('Progress cleared. A fresh season starts now.', 'success');
  }

  // ---------------- Event wiring ----------------
  function bindEvents() {
    $all('.nav-item').forEach(function (btn) {
      btn.addEventListener('click', function () { requestNavigate(btn.dataset.nav); });
    });

    $('brandHome').addEventListener('click', function (event) {
      event.preventDefault();
      requestNavigate('dashboard');
    });

    $('menuToggle').addEventListener('click', function () { document.body.classList.toggle('sidebar-open'); });
    $('sidebarScrim').addEventListener('click', closeSidebar);

    $('startQuizBtn').addEventListener('click', function () {
      generateAndStartQuiz(forge.topic, forge.difficulty);
    });

    $all('.topic-option').forEach(function (btn) {
      btn.addEventListener('click', function () {
        if (generating) { return; }
        forge.topic = btn.dataset.topic;
        updateForgeUI();
      });
    });
    $all('.difficulty-option').forEach(function (btn) {
      btn.addEventListener('click', function () {
        if (generating) { return; }
        forge.difficulty = btn.dataset.difficulty;
        updateForgeUI();
      });
    });

    $('forgeForm').addEventListener('submit', function (event) {
      event.preventDefault();
      generateAndStartQuiz(forge.topic, forge.difficulty);
    });

    $('optionsList').addEventListener('click', function (event) {
      var btn = event.target.closest ? event.target.closest('[data-option]') : null;
      if (btn) { selectOption(Number(btn.dataset.option)); }
    });
    $('quizPalette').addEventListener('click', function (event) {
      var btn = event.target.closest ? event.target.closest('[data-index]') : null;
      if (btn) { jumpToQuestion(Number(btn.dataset.index)); }
    });
    $('prevBtn').addEventListener('click', function () { moveQuiz(-1); });
    $('nextBtn').addEventListener('click', function () { moveQuiz(1); });
    $('submitBtn').addEventListener('click', function () { submitQuiz(false); });

    $('resetProgressBtn').addEventListener('click', resetProgress);

    // Delegated actions inside dynamically rendered views.
    document.addEventListener('click', function (event) {
      if (!event.target.closest) { return; }

      var goEl = event.target.closest('[data-go]');
      if (goEl) {
        event.preventDefault();
        requestNavigate(goEl.dataset.go);
        return;
      }

      var retryEl = event.target.closest('[data-action="retry"]');
      if (retryEl) {
        if (currentResult) {
          generateAndStartQuiz(currentResult.topicId, currentResult.difficultyId);
        } else {
          requestNavigate('create');
        }
        return;
      }

      var reviewEl = event.target.closest('[data-review-id]');
      if (reviewEl) {
        reviewHistoryEntry(reviewEl.getAttribute('data-review-id'));
      }
    });

    document.addEventListener('keydown', function (event) {
      if (event.key === 'Escape') { closeSidebar(); return; }
      if (currentView !== 'quiz' || !activeQuiz || activeQuiz.submitting) { return; }
      if (event.ctrlKey || event.metaKey || event.altKey) { return; }
      var key = String(event.key || '').toLowerCase();
      var optionKeys = { '1': 1, '2': 2, '3': 3, '4': 4, 'a': 1, 'b': 2, 'c': 3, 'd': 4 };
      if (optionKeys[key]) {
        event.preventDefault();
        selectOption(optionKeys[key]);
      } else if (event.key === 'ArrowLeft') {
        event.preventDefault();
        moveQuiz(-1);
      } else if (event.key === 'ArrowRight') {
        event.preventDefault();
        moveQuiz(1);
      }
    });

    window.addEventListener('beforeunload', function (event) {
      if (activeQuiz && !activeQuiz.submitting) {
        event.preventDefault();
        event.returnValue = '';
        return '';
      }
      return undefined;
    });
  }

  // ---------------- Init ----------------
  bindEvents();
  updateForgeUI();
  showView('dashboard');
  updateSideProgress(getStats());
})();
