// SumiFlow's page script: lays the chapter out in columns as wide as the screen (one column per page),
// tells the app how many pages it made (and on which page the #anchor of the address is), moves from page
// to page when the app asks, and highlights the words of a search.
(function () {
    var XHTML = 'http://www.w3.org/1999/xhtml';
    // The app sends search words without accents; each plain letter also matches its accented forms.
    var ACCENTS = {a: 'aàâä', e: 'eéèêë', i: 'iîï', o: 'oôö', u: 'uùûü', c: 'cç', y: 'yÿ'};

    function width() {
        return window.innerWidth;
    }

    function pageOf(element) {
        return Math.floor((element.getBoundingClientRect().left + window.pageXOffset) / width());
    }

    function anchorPage() {
        var id = decodeURIComponent(window.location.hash.substring(1));
        var target = id ? document.getElementById(id) : null;
        return target ? pageOf(target) : -1;
    }

    function layout() {
        var body = document.body;
        var style = window.getComputedStyle(body);
        var sides = parseFloat(style.paddingLeft) + parseFloat(style.paddingRight);
        body.style.webkitColumnWidth = (width() - sides) + 'px';
        body.style.height = window.innerHeight + 'px';
        var pages = Math.max(1, Math.round(document.documentElement.scrollWidth / width()));
        Sumi.laidOut(pages, anchorPage());
    }

    function letter(c) {
        var group = ACCENTS[c];
        return group ? '[' + group + ']' : c.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    }

    // Soft hyphens may sit inside a word: they are allowed between any two letters.
    function patternFor(term) {
        return new RegExp(term.split('').map(letter).join('­?'), 'gi');
    }

    function textNodes() {
        var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
        var nodes = [];
        while (walker.nextNode()) nodes.push(walker.currentNode);
        return nodes;
    }

    // Wraps every match in one text node, from the last one back, so earlier offsets stay right.
    function markIn(node, pattern) {
        var found = [], match, marks = [];
        pattern.lastIndex = 0;
        while ((match = pattern.exec(node.nodeValue)) !== null) found.push([match.index, match[0].length]);
        for (var i = found.length - 1; i >= 0; i--) {
            var range = document.createRange();
            range.setStart(node, found[i][0]);
            range.setEnd(node, found[i][0] + found[i][1]);
            var span = document.createElementNS(XHTML, 'span');
            span.className = 'sumi-mark';
            range.surroundContents(span);
            marks.unshift(span);
        }
        return marks;
    }

    window.sumiGo = function (page) {
        window.scrollTo(page * width(), 0);    };

    // Highlights the words and tells the app the page of the one chosen (the nth in the chapter); if the
    // page and the app counted differently, the first one from about where it was found.
    window.sumiMark = function (term, near, nth) {
        var pattern = patternFor(term), marks = [];
        textNodes().forEach(function (node) {
            marks = marks.concat(markIn(node, pattern));
        });
        Sumi.found(marks[nth] ? pageOf(marks[nth]) : nearest(marks, near));
    };

    function nearest(marks, near) {
        for (var i = 0; i < marks.length; i++) {
            if (pageOf(marks[i]) >= near - 1) return pageOf(marks[i]);
        }
        return near;
    }

    // The browser fetches each @font-face file (regular, bold, italic...) only once some text needs it, which
    // can be after the load event: pages counted before that would shift. So every declared face is put to
    // use on a hidden word first, and the pages are counted once each one has replaced its fallback.
    var PROBE = 'mmmmmwwwwwlliiAVA';
    var FONT_WAIT_MS = 3000;
    var FONT_POLL_MS = 50;

    function fontFaces() {
        var faces = [];
        [].forEach.call(document.styleSheets, function (sheet) {
            [].forEach.call(sheet.cssRules || [], function (rule) {
                if (rule.type === 5) faces.push(rule.style);
            });
        });
        return faces;
    }

    function probe(family, face) {
        var span = document.createElementNS(XHTML, 'span');
        span.textContent = PROBE;
        span.style.cssText = 'position:absolute;visibility:hidden;white-space:nowrap;font-size:40px;'
            + 'font-family:' + family + ' !important;font-weight:' + (face.fontWeight || 'normal')
            + ';font-style:' + (face.fontStyle || 'normal');
        document.body.appendChild(span);
        return span;
    }

    // One pair per face: the face itself, falling back to monospace, and monospace alone.
    function probes() {
        return fontFaces().map(function (face) {
            return [probe(face.fontFamily + ', monospace', face), probe('monospace', face)];
        });
    }

    function whenFontsLoaded(then) {
        var pairs = probes(), waited = 0;
        (function check() {
            var loading = pairs.some(function (pair) { return pair[0].offsetWidth === pair[1].offsetWidth; });
            if (loading && waited < FONT_WAIT_MS) {
                waited += FONT_POLL_MS;
                setTimeout(check, FONT_POLL_MS);
                return;
            }
            pairs.forEach(function (pair) { pair.forEach(function (span) { span.parentNode.removeChild(span); }); });            then();
        })();
    }

    window.addEventListener('load', function () {
        whenFontsLoaded(layout);
    });
})();
