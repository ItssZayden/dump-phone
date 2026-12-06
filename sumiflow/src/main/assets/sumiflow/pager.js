// SumiFlow's page script: lays the chapter out in columns as wide as the screen (one column per page), or, in
// continuous mode, as one long column where a page is a screen less a strip seen again; tells the app how many pages
// it made (and on which page the #anchor of the address is), moves from page
// to page when the app asks, and highlights the words of a search.
(function () {
    var XHTML = 'http://www.w3.org/1999/xhtml';
    // The app sends search words without accents; each plain letter also matches its accented forms.
    var ACCENTS = {a: 'aàâä', e: 'eéèêë', i: 'iîï', o: 'oôö', u: 'uùûü', c: 'cç', y: 'yÿ'};

    // Asked once per chapter: changing the mode loads the chapter again.
    var SCROLLING = Sumi.scrolling();
    // In continuous mode, the bottom of a screen shows again at the top of the next.
    var SEEN_AGAIN = 48;

    function width() {
        return window.innerWidth;
    }

    // In continuous mode, the top and bottom margins stay on screen: strips of the page's colour over the text.
    var strips = {top: 0, bottom: 0};

    // The length of a page along the way the text goes: across, or down in continuous mode, where only the
    // screen between the strips shows text.
    function step() {
        if (!SCROLLING) return width();
        return Math.max(1, window.innerHeight - strips.top - strips.bottom - SEEN_AGAIN);
    }

    function offset() {
        return SCROLLING ? window.pageYOffset : window.pageXOffset;
    }

    // The page a box on screen starts on.
    function pageAt(rect) {
        return Math.floor(((SCROLLING ? rect.top : rect.left) + offset()) / step());
    }

    function pageOf(element) {
        return pageAt(element.getBoundingClientRect());
    }

    // The address may name an element of the chapter, or "sumi-char-N": the Nth character of its text,
    // which the app uses to stay at the same words when the font or the margins change.
    function anchorPage() {
        var id = decodeURIComponent(window.location.hash.substring(1));
        var rank = /^sumi-char-([0-9]+)$/.exec(id);
        if (rank) return charPage(flatText(), parseInt(rank[1], 10));
        if (id.indexOf('sumi-xp-') === 0) return xpointerPage(id.substring(8));
        var target = id ? document.getElementById(id) : null;
        return target ? pageOf(target) : -1;
    }

    // KOReader's place: steps from the root such as "body", "div[2]" or "text()[3]" (counted from 1 among the
    // children of the same kind; KOReader skips text made only of spaces), then ".N", a character of that text.
    // Where a step leads nowhere, the last element reached answers.
    function xpointerPage(path) {
        var parts = /^(.*?)(?:\.([0-9]+))?$/.exec(path);
        var node = document.documentElement, steps = parts[1].split('/');
        for (var i = 0; i < steps.length; i++) {
            var next = steps[i] ? childAt(node, steps[i]) : node;
            if (!next) break;
            node = next;
        }
        if (node.nodeType !== 3) return pageOf(node);
        var page = textPage(node, parseInt(parts[2] || '0', 10));
        return page >= 0 ? page : pageOf(node.parentNode);
    }

    function childAt(node, step) {
        var m = /^([^\[]+)(?:\[([0-9]+)\])?$/.exec(step);
        if (!m) return null;
        var name = m[1] === 'text()' ? null : m[1].toLowerCase(), left = parseInt(m[2] || '1', 10);
        for (var c = node.firstChild; c; c = c.nextSibling) {
            if (sameKind(c, name) && --left === 0) return c;
        }
        return null;
    }

    function sameKind(node, name) {
        if (name === null) return node.nodeType === 3 && /\S/.test(node.nodeValue);
        return node.nodeType === 1 && node.localName.toLowerCase() === name;
    }

    // The page of character "offset" of a text; the soft hyphens SumiFlow adds were never in KOReader's text.
    function textPage(node, offset) {
        var places = [], seen = 0;
        for (var i = 0; i < node.nodeValue.length; i++) {
            if (node.nodeValue.charAt(i) === SOFT_HYPHEN) continue;
            if (seen++ >= offset) places.push({node: node, offset: i});
        }
        return charPage({places: places}, 0);
    }

    // The page a character of the flat text is on, or -1 past the end. A space the layout swallowed has no
    // place on screen: the next character that has one answers for it.
    function charPage(flat, index) {
        for (var i = index; i < flat.places.length; i++) {
            var range = document.createRange();
            range.setStart(flat.places[i].node, flat.places[i].offset);
            range.setEnd(flat.places[i].node, flat.places[i].offset + 1);
            var rect = range.getClientRects()[0];
            if (rect && rect.width > 0) return pageAt(rect);
        }
        return -1;
    }

    // The rank in the flat text of the first character on the page shown, or -1 when nothing follows.
    // Pages follow the text's order, so it is found by halving.
    window.sumiFirstChar = function () {
        var flat = flatText();
        var shown = window.sumiShown();
        var low = 0, high = flat.places.length;
        while (low < high) {
            var middle = (low + high) >> 1;
            var page = charPage(flat, middle);
            if (page >= 0 && page < shown) low = middle + 1; else high = middle;
        }
        return low < flat.places.length ? low : -1;
    };

    // The page on screen; in continuous mode the reader scrolls freely: the nearest page, the last at the end.
    window.sumiShown = function () {
        if (!SCROLLING) return Math.round(offset() / step());
        var end = lastScroll();
        return offset() >= end - 1 ? Math.ceil(end / step()) : Math.round(offset() / step());
    };

    function lastScroll() {
        return Math.max(0, document.documentElement.scrollHeight - window.innerHeight);
    }

    // One long column: the page as high as its text, the window free to move down it.
    function layoutDown() {
        document.documentElement.style.height = 'auto';
        document.documentElement.style.overflow = 'visible';
        document.body.style.height = 'auto';
        var style = window.getComputedStyle(document.body);
        strips.top = strip('top', parseFloat(style.paddingTop));
        strips.bottom = strip('bottom', parseFloat(style.paddingBottom));
        Sumi.laidOut(Math.ceil(lastScroll() / step()) + 1, anchorPage());
    }

    // A strip as high as the margin on that side, fixed to the screen, above the text; its height.
    function strip(side, height) {
        var div = document.createElementNS(XHTML, 'div');
        div.style.cssText = 'position:fixed;left:0;right:0;' + side + ':0;height:' + height + 'px;z-index:2147483647;'
            + 'background:' + window.getComputedStyle(document.documentElement).backgroundColor + ' !important;';
        document.documentElement.appendChild(div);
        return height;
    }

    function layout() {
        if (SCROLLING) return layoutDown();
        var body = document.body;
        var style = window.getComputedStyle(body);
        var sides = parseFloat(style.paddingLeft) + parseFloat(style.paddingRight);
        body.style.webkitColumnWidth = (width() - sides) + 'px';
        body.style.height = window.innerHeight + 'px';
        var columns = Math.max(1, Math.round(document.documentElement.scrollWidth / width()));
        var pages = Math.min(columns, lastContentPage() + 1);
        Sumi.laidOut(pages, anchorPage());
    }

    // A bottom margin or padding may spill into one more column with nothing to read in it: the pages end
    // with the last text or picture. Columns follow the document's order, so it is found from the end.
    function lastContentPage() {
        var shown = contentNodes();
        for (var i = shown.length - 1; i >= 0; i--) {
            var right = rightEdge(shown[i]);
            if (right > 0) return Math.floor((right - 1 + window.pageXOffset) / width());
        }
        return Infinity;
    }

    function contentNodes() {
        var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT | NodeFilter.SHOW_ELEMENT, {
            acceptNode: function (node) {
                var content = node.nodeType === 3 ? /\S/.test(node.nodeValue) : /^(img|svg|image)$/i.test(node.localName);
                return content ? NodeFilter.FILTER_ACCEPT : NodeFilter.FILTER_SKIP;
            }
        }, false);
        var nodes = [];
        while (walker.nextNode()) nodes.push(walker.currentNode);
        return nodes;
    }

    // The right side of the node's last box on screen; 0 when it shows nothing.
    function rightEdge(node) {
        var range = document.createRange();
        range.selectNode(node);
        var rects = range.getClientRects(), right = 0;
        for (var i = 0; i < rects.length; i++) right = rects[i].width > 0 ? Math.max(right, rects[i].right) : right;
        return right;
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
        if (SCROLLING) window.scrollTo(0, Math.min(page * step(), lastScroll()));
        else window.scrollTo(page * width(), 0);
    };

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

    // --- highlights. The chapter's text is read as one string: soft hyphens left out, each run of spaces
    // made one space. Each of its characters remembers its text node and offset, so a passage found in the
    // string can be wrapped in the page, even across italics or links.

    var SOFT_HYPHEN = '­';

    function flatText() {
        var chars = [], places = [];
        textNodes().forEach(function (node) {
            for (var i = 0; i < node.nodeValue.length; i++) addChar(chars, places, node, i);
        });
        return {text: chars.join(''), places: places};
    }

    function addChar(chars, places, node, i) {
        var c = node.nodeValue.charAt(i);
        var space = /\s/.test(c);
        if (c === SOFT_HYPHEN || (space && (chars.length === 0 || chars[chars.length - 1] === ' '))) return;
        chars.push(space ? ' ' : c);
        places.push({node: node, offset: i});
    }

    function clean(text) {
        return text.split(SOFT_HYPHEN).join('').replace(/\s+/g, ' ').replace(/^ | $/g, '');
    }

    // Where the nth passage with these words starts in the flat text, or -1.
    function nthIndex(flat, text, nth) {
        var at = flat.text.indexOf(text);
        for (var n = 0; n < nth && at >= 0; n++) at = flat.text.indexOf(text, at + 1);
        return at;
    }

    // Wraps flat[start, end) in spans of the class, one per text node it crosses; returns them in order.
    function wrap(flat, start, end, className) {
        var spans = [], i = start;
        while (i < end) {
            var node = flat.places[i].node, j = i;
            while (j + 1 < end && flat.places[j + 1].node === node) j++;
            spans.push(wrapOne(node, flat.places[i].offset, flat.places[j].offset + 1, className));
            i = j + 1;
        }
        return spans;
    }

    function wrapOne(node, from, to, className) {
        var range = document.createRange();
        range.setStart(node, from);
        range.setEnd(node, to);
        var span = document.createElementNS(XHTML, 'span');
        span.className = className;
        range.surroundContents(span);
        return span;
    }

    function unwrapAll(className) {
        [].slice.call(document.querySelectorAll('span.' + className)).forEach(function (span) {
            var parent = span.parentNode;
            while (span.firstChild) parent.insertBefore(span.firstChild, span);
            parent.removeChild(span);
            parent.normalize();
        });
    }

    // Paints the chapter's highlights ({t: words, n: nth}); with a focus, tells the app the page of that one
    // (or the page near where it was thought to be, if its words are no longer found).
    window.sumiHighlights = function (list, focus, near) {
        unwrapAll('sumi-hl');
        var first = list.map(function (h) {
            var flat = flatText(), words = clean(h.t), at = nthIndex(flat, words, h.n);
            return at < 0 ? null : wrap(flat, at, at + words.length, 'sumi-hl')[0];
        });
        if (focus >= 0) Sumi.found(first[focus] ? pageOf(first[focus]) : near);
    };

    // --- choosing words: a long press on the first word, then one on the last.

    var pick = null;

    function wordAt(x, y) {
        var caret = textCaret(document.caretRangeFromPoint(x, y));
        if (!caret) return null;
        var text = caret.node.nodeValue, from = startOfWordAt(text, caret.offset), to = from;
        while (from > 0 && isWordChar(text.charAt(from - 1))) from--;
        while (to < text.length && isWordChar(text.charAt(to))) to++;
        return to > from ? {node: caret.node, from: from, to: to} : null;
    }

    // On a word already marked, the browser may answer with the mark itself, or with the end of the text
    // just before it: the mark's text is meant.
    function textCaret(range) {
        if (!range) return null;
        if (range.startContainer.nodeType === 3) return atOrAfter(range.startContainer, range.startOffset);
        var inside = range.startContainer.childNodes[range.startOffset] || range.startContainer;
        var node = firstTextIn(inside) || (inside.nodeType === 3 ? inside : null);
        return node ? {node: node, offset: 0} : null;
    }

    function atOrAfter(node, offset) {
        if (/\S/.test(node.nodeValue.substring(offset))) return {node: node, offset: offset};
        var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
        walker.currentNode = node;
        var next = walker.nextNode();
        return next ? {node: next, offset: 0} : null;
    }

    // A press on the space before a word lands between two words: it means the word that follows.
    function startOfWordAt(text, at) {
        return isWordChar(text.charAt(at)) || isWordChar(text.charAt(at - 1)) ? at : at + 1;
    }

    function isWordChar(c) {
        return c === SOFT_HYPHEN || /[0-9A-Za-zÀ-ɏ'’-]/.test(c);
    }

    function flatIndex(flat, node, offset) {
        for (var i = 0; i < flat.places.length; i++) {
            var p = flat.places[i];
            if (p.node === node && p.offset >= offset) return i;
        }
        return -1;
    }

    // x and y are in the phone's pixels; the page is narrower in its own CSS pixels.
    // The link under a tap, as {href, label, type, note}, or null. A note call is small: a tap close to it
    // counts too. The note is the text of the element the link names, in this chapter or in another file.
    var NEAR = [[0, 0], [-12, 0], [12, 0], [0, -12], [0, 12]];
    window.sumiLinkAt = function (x, y, viewWidth) {
        var scale = window.innerWidth / viewWidth;
        for (var i = 0; i < NEAR.length; i++) {
            var link = linkIn(document.elementFromPoint(x * scale + NEAR[i][0], y * scale + NEAR[i][1]));
            if (link) return {href: link.getAttribute('href'), label: link.textContent, type: typeOf(link), note: noteOf(link)};
        }
        return null;
    };

    function linkIn(node) {
        while (node && !(node.nodeType === 1 && node.nodeName.toLowerCase() === 'a' && node.getAttribute('href'))) {
            node = node.parentNode;
        }
        return node;
    }

    function typeOf(link) {
        return link.getAttributeNS('http://www.idpf.org/2007/ops', 'type') || link.getAttribute('epub:type') || '';
    }

    function noteOf(link) {
        var hash = link.href.indexOf('#');
        if (hash < 0) return '';
        var file = link.href.substring(0, hash), here = window.location.href.split('#')[0];
        var doc = file === here ? document : fetched(file);
        var target = doc ? doc.getElementById(decodeURIComponent(link.href.substring(hash + 1))) : null;
        return target ? blockOf(target).textContent : '';
    }

    // Another file of the book, read without showing it.
    function fetched(file) {
        try {
            var request = new XMLHttpRequest();
            request.open('GET', file, false);
            request.send();
            var doc = document.implementation.createHTMLDocument('');
            doc.documentElement.innerHTML = request.responseText;
            return doc;
        } catch (e) {
            return null;
        }
    }

    // A note often names only its number ("<a id='n2'>2</a> The note…"): its whole paragraph is meant.
    var INLINE = /^(a|span|sup|sub|em|i|b|strong|small)$/;
    function blockOf(element) {
        var block = element;
        while (block.parentNode && block.parentNode.nodeType === 1 && block.parentNode.nodeName.toLowerCase() !== 'body'
                && (INLINE.test(block.nodeName.toLowerCase()) || clean(block.textContent).length < 4)) {
            block = block.parentNode;
        }
        return block;
    }

    window.sumiPick = function (x, y, viewWidth) {
        var scale = window.innerWidth / viewWidth;
        var word = wordAt(x * scale, y * scale);
        if (!word) return;
        if (pick === null) startPick(word); else endPick(word);
    };

    function startPick(word) {
        pick = wrapOne(word.node, word.from, word.to, 'sumi-pick');
        Sumi.wordPressed(clean(pick.textContent));
    }

    // The definition was closed without starting a highlight.
    window.sumiCancelPick = function () {
        pick = null;
        unwrapAll('sumi-pick');
    };

    // The passage runs from the start of the earlier word to the end of the later one.
    function endPick(word) {
        var last = wrapOne(word.node, word.from, word.to, 'sumi-pick');
        var flat = flatText();
        var a = flatIndex(flat, firstTextIn(pick), 0), b = flatIndex(flat, firstTextIn(last), 0);
        var start = Math.min(a, b), end = Math.max(a + clean(pick.textContent).length, b + clean(last.textContent).length);
        var text = flat.text.substring(start, end);
        pick = null;
        unwrapAll('sumi-pick');
        Sumi.picked(text, countBefore(flat.text, text, start), start / Math.max(1, flat.text.length));
    }

    // A second press on the first word wraps it again, inside the first mark, leaving an empty text before
    // the new one: the first text with letters is meant.
    function firstTextIn(element) {
        var walker = document.createTreeWalker(element, NodeFilter.SHOW_TEXT, null, false), node;
        while ((node = walker.nextNode()) !== null && !/\S/.test(node.nodeValue)) continue;
        return node;
    }

    function countBefore(all, text, start) {
        var n = 0;
        for (var at = all.indexOf(text); at >= 0 && at < start; at = all.indexOf(text, at + 1)) n++;
        return n;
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
