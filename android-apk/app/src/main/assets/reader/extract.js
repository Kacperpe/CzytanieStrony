// Wyciąga artykuł ze strony: czysty HTML do trybu czytania i tekst do lektora.
// Korzysta z Readability (Mozilla, Apache 2.0). Bierze tylko to, co strona faktycznie pokazuje —
// elementy ukryte są pomijane, a oryginalna strona nie jest zmieniana.
function czExtract() {
  var JUNK = 'nav,aside,footer,form,button,iframe,[role="navigation"],[role="complementary"],[role="dialog"],' +
    '.ad,.ads,.advert,.advertisement,.adsbygoogle,[id^="google_ads"],[id^="div-gpt-ad"],.share,.social,.related,' +
    '.newsletter,.comments,#comments,.cookie,.paywall';
  var BLOCK = /^(P|DIV|SECTION|ARTICLE|MAIN|HEADER|H[1-6]|UL|OL|LI|BLOCKQUOTE|PRE|TABLE|TR|DL|DT|DD|FIGURE|HR)$/;
  var KEEP = /^(SCRIPT|NOSCRIPT|STYLE|SOURCE|TRACK|TEMPLATE|IMG|PICTURE|BR|WBR)$/;

  function esc(s) {
    return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  // Kopia strony bez elementów, których użytkownik nie widzi
  function visibleClone() {
    var copy = document.cloneNode(true);
    if (!document.body || !copy.body) return copy;
    var live = document.body.querySelectorAll('*'), dup = copy.body.querySelectorAll('*'), drop = [];
    if (live.length === dup.length) {
      for (var i = 0; i < live.length; i++) {
        if (KEEP.test(live[i].tagName)) continue;
        var cs = window.getComputedStyle(live[i]);
        if (cs.display === 'none' || cs.visibility === 'hidden') drop.push(dup[i]);
      }
    }
    copy.body.querySelectorAll(JUNK).forEach(function (e) { drop.push(e); });
    drop.forEach(function (e) { if (e.parentNode) e.parentNode.removeChild(e); });
    return copy;
  }

  // Usuwa skrypty, style i atrybuty; zostają tylko linki i obrazki http(s)
  function sanitize(root) {
    root.querySelectorAll('script,style,link,meta,base,iframe,object,embed,form,input,button,select,textarea,svg,' +
      'video,audio,noscript,template').forEach(function (e) { e.remove(); });
    root.querySelectorAll('*').forEach(function (e) {
      Array.prototype.slice.call(e.attributes).forEach(function (a) {
        var n = a.name.toLowerCase(), v = a.value.trim();
        var ok = (n === 'href' && e.tagName === 'A' && /^https?:/i.test(v)) ||
          (n === 'src' && e.tagName === 'IMG' && /^(https?:|data:image\/)/i.test(v)) ||
          (n === 'srcset' && /^(IMG|SOURCE)$/.test(e.tagName)) ||
          n === 'alt' || n === 'colspan' || n === 'rowspan';
        if (!ok) e.removeAttribute(a.name);
      });
    });
    root.querySelectorAll('img').forEach(function (e) {
      if (!e.getAttribute('src') && !e.getAttribute('srcset')) e.remove();
    });
  }

  // Tekst dla lektora: akapity osobno, bez podpisów pod zdjęciami
  function toText(root) {
    var out = '';
    (function walk(n) {
      if (n.nodeType === 3) { out += n.nodeValue.replace(/\s+/g, ' '); return; }
      if (n.nodeType !== 1 || n.tagName === 'FIGCAPTION') return;
      if (n.tagName === 'BR') { out += '\n'; return; }
      var block = BLOCK.test(n.tagName);
      if (block) out += '\n\n';
      for (var c = n.firstChild; c; c = c.nextSibling) walk(c);
      if (n.tagName === 'TD' || n.tagName === 'TH') out += ' ';
      if (block) out += '\n\n';
    })(root);
    return out.replace(/ *\n */g, '\n').replace(/\n{3,}/g, '\n\n').trim();
  }

  // Strona sama oznacza artykuł jako dostępny tylko dla subskrybentów (schema.org)
  function subscribersOnly() {
    var found = false;
    document.querySelectorAll('script[type="application/ld+json"]').forEach(function (s) {
      if (/"isAccessibleForFree"\s*:\s*"?false/i.test(s.textContent)) found = true;
    });
    var tier = document.querySelector('meta[property="article:content_tier"]');
    return found || !!(tier && /locked/i.test(tier.content));
  }

  var h1 = document.querySelector('h1');
  var og = document.querySelector('meta[property="og:title"]');
  var title = (h1 && h1.textContent.replace(/\s+/g, ' ').trim()) || (og && og.content) || document.title || '';
  var art = null;
  try { art = new Readability(visibleClone()).parse(); } catch (e) {}

  var html = '', text = '', box = document.implementation.createHTMLDocument('').createElement('div');
  if (art && art.content) {
    box.innerHTML = art.content;
    sanitize(box);
    var head = box.querySelector('h1,h2');
    if (head && head.textContent.replace(/\s+/g, ' ').trim() === title) head.remove();
    text = toText(box);
  }
  if (text.length < 40) {
    // Nietypowa strona — weź widoczny tekst
    text = document.body ? document.body.innerText : '';
    html = text.split(/\n+/).map(function (p) { return p.trim() ? '<p>' + esc(p.trim()) + '</p>' : ''; }).join('');
  } else {
    if (!box.querySelector('img')) {
      var pic = document.querySelector('meta[property="og:image"]');
      if (pic && /^https?:/i.test(pic.content)) html += '<img src="' + esc(pic.content) + '" alt="">';
    }
    if (art.byline) html = '<p class="byline">' + esc(art.byline.replace(/\s+/g, ' ').trim()) + '</p>' + html;
    html += box.innerHTML;
  }
  return JSON.stringify({ title: title, text: text, html: html, subscribersOnly: subscribersOnly() });
}
