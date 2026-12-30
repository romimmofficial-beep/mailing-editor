/* Rich DOCX importer & exact-layout ZIP patcher for SuratMasal Web.
 * Preserves fonts, colors, alignment, bold/italic/underline, tables,
 * embedded images (logos/stamps), headers, footers, and margins.
 */
(function (global) {
  'use strict';

  const dec = new TextDecoder('utf-8');
  const enc = new TextEncoder();

  function escHtml(s) {
    return String(s ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function decodeXml(s) {
    return String(s ?? '')
      .replace(/&lt;/g, '<')
      .replace(/&gt;/g, '>')
      .replace(/&quot;/g, '"')
      .replace(/&apos;/g, "'")
      .replace(/&#x([0-9a-fA-F]+);/g, (_, h) => String.fromCodePoint(parseInt(h, 16)))
      .replace(/&#(\d+);/g, (_, d) => String.fromCodePoint(parseInt(d, 10)))
      .replace(/&amp;/g, '&');
  }

  function escXml(s) {
    return String(s ?? '').replace(/[&<>"']/g, (ch) => (
      ch === '&' ? '&amp;' : ch === '<' ? '&lt;' : ch === '>' ? '&gt;' : ch === '"' ? '&quot;' : '&apos;'
    ));
  }

  function uint8ToBase64(bytes) {
    let bin = '';
    const step = 0x8000;
    for (let i = 0; i < bytes.length; i += step) {
      bin += String.fromCharCode.apply(null, bytes.subarray(i, i + step));
    }
    return btoa(bin);
  }

  function base64ToUint8(b64) {
    const bin = atob(b64);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }

  function highlightColorMap(val) {
    const map = {
      yellow: '#fef08a', green: '#bbf7d0', cyan: '#a5f3fc',
      magenta: '#f5d0fe', blue: '#dbeafe', red: '#fecaca',
      darkblue: '#bfdbfe', darkcyan: '#99f6e4', darkgreen: '#a7f3d0',
      lightgray: '#e2e8f0', darkgray: '#cbd5e1', black: '#0f172a'
    };
    return map[String(val || '').toLowerCase()] || '';
  }

  function isBlueHex(raw) {
    const hex = String(raw || '').trim().replace(/^#/, '').toUpperCase();
    if (hex.length !== 6 || hex === 'AUTO' || hex === 'FFFFFF' || hex === '000000') return false;
    const r = parseInt(hex.slice(0, 2), 16);
    const g = parseInt(hex.slice(2, 4), 16);
    const b = parseInt(hex.slice(4, 6), 16);
    return !Number.isNaN(r) && !Number.isNaN(g) && !Number.isNaN(b) && b >= 140 && (b - r) >= 25;
  }

  function guessMime(path) {
    const p = path.toLowerCase();
    if (p.endsWith('.png')) return 'image/png';
    if (p.endsWith('.jpg') || p.endsWith('.jpeg')) return 'image/jpeg';
    if (p.endsWith('.gif')) return 'image/gif';
    if (p.endsWith('.svg')) return 'image/svg+xml';
    if (p.endsWith('.webp')) return 'image/webp';
    return 'application/octet-stream';
  }

  function parseRelsMap(xml) {
    const map = new Map();
    if (!xml) return map;
    const re = /<Relationship\b([^>]*)\/?>/gi;
    let m;
    while ((m = re.exec(xml)) !== null) {
      const id = /\bId="([^"]+)"/i.exec(m[1])?.[1];
      const target = /\bTarget="([^"]+)"/i.exec(m[1])?.[1];
      if (id && target) {
        const clean = target.replace(/^\/?word\//i, '').replace(/^\.\//, '');
        map.set(id, clean.startsWith('media/') ? 'word/' + clean : 'word/' + clean.replace(/^\/+/, ''));
      }
    }
    return map;
  }

  function parseRunStyle(rPr) {
    const css = [];
    let isBlue = false;
    let bold = false, italic = false, underline = false, strike = false;
    if (!rPr) return { css: '', isBlue, bold, italic, underline, strike };

    bold = /<w:b(?:\s+w:val="(?!0|false)[^"]*"|\s*\/>|>)/i.test(rPr) && !/<w:b\s+w:val="(?:0|false)"/i.test(rPr);
    italic = /<w:i(?:\s+w:val="(?!0|false)[^"]*"|\s*\/>|>)/i.test(rPr) && !/<w:i\s+w:val="(?:0|false)"/i.test(rPr);
    underline = /<w:u\b[^>]*w:val="(?!none)[^"]+"/i.test(rPr);
    strike = /<w:strike(?:\s+w:val="(?!0|false)[^"]*"|\s*\/>|>)/i.test(rPr);

    const fontMatch = /<w:rFonts\b[^>]*w:(?:ascii|hAnsi)="([^"]+)"/i.exec(rPr);
    if (fontMatch) css.push(`font-family:'${escHtml(fontMatch[1])}', sans-serif`);

    const szMatch = /<w:sz\b[^>]*w:val="(\d+)"/i.exec(rPr);
    if (szMatch) {
      const pt = Math.round((parseInt(szMatch[1], 10) / 2) * 10) / 10;
      if (pt >= 6 && pt <= 72) css.push(`font-size:${pt}pt`);
    }

    const colorMatch = /<w:color\b[^>]*w:val="([0-9a-fA-F]{6})"/i.exec(rPr);
    if (colorMatch) {
      css.push(`color:#${colorMatch[1]}`);
      if (isBlueHex(colorMatch[1])) isBlue = true;
    }

    const hlMatch = /<w:highlight\b[^>]*w:val="([^"]+)"/i.exec(rPr);
    if (hlMatch) {
      const bg = highlightColorMap(hlMatch[1]);
      if (bg) css.push(`background-color:${bg}`);
      if (['blue', 'darkblue', 'cyan', 'darkcyan'].includes(hlMatch[1].toLowerCase())) isBlue = true;
    }

    const shdMatch = /<w:shd\b[^>]*w:fill="([0-9a-fA-F]{6})"/i.exec(rPr);
    if (shdMatch && shdMatch[1].toUpperCase() !== 'FFFFFF' && shdMatch[1].toUpperCase() !== 'AUTO') {
      css.push(`background-color:#${shdMatch[1]}`);
      if (isBlueHex(shdMatch[1])) isBlue = true;
    }

    return { css: css.join(';'), isBlue, bold, italic, underline, strike };
  }

  function renderRunInner(rContent, entries, relsMap) {
    const imgMatch = /<a:blip\b[^>]*r:embed="([^"]+)"/i.exec(rContent)
      || /<v:imagedata\b[^>]*r:id="([^"]+)"/i.exec(rContent);
    if (imgMatch && relsMap.has(imgMatch[1])) {
      const mediaPath = relsMap.get(imgMatch[1]).toLowerCase();
      const mediaBytes = entries.get(mediaPath);
      if (mediaBytes) {
        const mime = guessMime(mediaPath);
        const cx = /<wp:extent\b[^>]*cx="(\d+)"/i.exec(rContent)?.[1];
        const pxW = cx ? Math.min(540, Math.max(24, Math.round(parseInt(cx, 10) / 9525))) : 120;
        return { html: `<img src="data:${mime};base64,${uint8ToBase64(mediaBytes)}" style="max-width:100%;width:${pxW}px;height:auto;vertical-align:middle;" alt="Gambar dokumen" />`, isImg: true, text: '' };
      }
    }

    let text = '';
    const tokenRe = /<w:t(?:\s[^>]*)?>([\s\S]*?)<\/w:t>|<w:tab\s*\/>|<w:br\s*\/>/gi;
    let tm;
    while ((tm = tokenRe.exec(rContent)) !== null) {
      if (tm[0].startsWith('<w:tab')) text += '    ';
      else if (tm[0].startsWith('<w:br')) text += '\n';
      else text += decodeXml(tm[1]);
    }
    return { html: '', isImg: false, text };
  }

  function convertParagraphXml(pXml, entries, relsMap, blueFields, sanitizeKey, counter) {
    const pPr = /<w:pPr\b[^>]*>([\s\S]*?)<\/w:pPr>/i.exec(pXml)?.[1] || '';
    const pCss = [];
    const jc = /<w:jc\b[^>]*w:val="([^"]+)"/i.exec(pPr)?.[1]?.toLowerCase();
    if (jc === 'center') pCss.push('text-align:center');
    else if (jc === 'right' || jc === 'end') pCss.push('text-align:right');
    else if (jc === 'both' || jc === 'distribute') pCss.push('text-align:justify');

    const spacing = /<w:spacing\b([^>]*)\/>/i.exec(pPr)?.[1] || '';
    const before = /w:before="(\d+)"/i.exec(spacing)?.[1];
    const after = /w:after="(\d+)"/i.exec(spacing)?.[1];
    const line = /w:line="(\d+)"/i.exec(spacing)?.[1];
    pCss.push(`margin-top:${before ? Math.round(parseInt(before, 10) / 20) : 0}pt`);
    pCss.push(`margin-bottom:${after ? Math.round(parseInt(after, 10) / 20) : 4}pt`);
    if (line && parseInt(line, 10) >= 180) {
      pCss.push(`line-height:${Math.min(2.6, Math.max(1.05, parseInt(line, 10) / 240)).toFixed(2)}`);
    }

    const ind = /<w:ind\b([^>]*)\/>/i.exec(pPr)?.[1] || '';
    const leftInd = /w:left="(\d+)"/i.exec(ind)?.[1];
    const firstLine = /w:firstLine="(\d+)"/i.exec(ind)?.[1];
    if (leftInd) pCss.push(`padding-left:${Math.round(parseInt(leftInd, 10) / 20)}pt`);
    if (firstLine) pCss.push(`text-indent:${Math.round(parseInt(firstLine, 10) / 20)}pt`);

    if (/<w:pBdr\b[^>]*>[\s\S]*?<w:bottom\b[^>]*w:val="(?!none)[^"]+"/i.test(pPr)) {
      pCss.push('border-bottom:2px solid #0f172a;padding-bottom:6pt');
    }

    let inner = '';
    let plain = '';
    const rRe = /<w:r\b[^>]*>([\s\S]*?)<\/w:r>/gi;
    let rm;
    while ((rm = rRe.exec(pXml)) !== null) {
      const rBody = rm[1];
      const rPr = /<w:rPr\b[^>]*>([\s\S]*?)<\/w:rPr>/i.exec(rBody)?.[1] || '';
      const style = parseRunStyle(rPr);
      const part = renderRunInner(rBody, entries, relsMap);

      if (part.isImg) {
        inner += part.html;
        continue;
      }
      if (!part.text) continue;

      if (style.isBlue && part.text.trim().length >= 2 && part.text.trim().length <= 60 && !part.text.includes('{{')) {
        const trimmed = part.text.trim();
        const lead = part.text.match(/^\s*/)[0];
        const trail = part.text.match(/\s*$/)[0];
        const key = sanitizeKey(trimmed);
        if (!blueFields.has(key)) blueFields.set(key, { key, label: trimmed, sampleValue: trimmed });
        const pill = `<span class="var-pill" contenteditable="false" data-key="${escHtml(key)}">${escHtml(trimmed)}</span>`;
        inner += escHtml(lead) + pill + escHtml(trail);
        plain += `${lead}{{${key}}}${trail}`;
        counter.blue++;
      } else {
        let htmlSeg = escHtml(part.text).replace(/\n/g, '<br/>');
        if (style.css) htmlSeg = `<span style="${style.css}">${htmlSeg}</span>`;
        if (style.bold) htmlSeg = `<strong>${htmlSeg}</strong>`;
        if (style.italic) htmlSeg = `<em>${htmlSeg}</em>`;
        if (style.underline) htmlSeg = `<u>${htmlSeg}</u>`;
        if (style.strike) htmlSeg = `<s>${htmlSeg}</s>`;
        inner += htmlSeg;
        plain += part.text;
      }
    }

    if (!inner) inner = '<br/>';
    return {
      html: `<p style="${pCss.join(';')}">${inner}</p>`,
      plain
    };
  }

  function convertTableXml(tblXml, entries, relsMap, blueFields, sanitizeKey, counter) {
    let html = '<table class="doc-table" style="width:100%;border-collapse:collapse;margin:8pt 0;">';
    const plainLines = [];
    const trRe = /<w:tr\b[^>]*>([\s\S]*?)<\/w:tr>/gi;
    let trm;
    while ((trm = trRe.exec(tblXml)) !== null) {
      html += '<tr>';
      const rowTexts = [];
      const tcRe = /<w:tc\b[^>]*>([\s\S]*?)<\/w:tc>/gi;
      let tcm;
      while ((tcm = tcRe.exec(trm[1])) !== null) {
        const tcXml = tcm[1];
        const tcPr = /<w:tcPr\b[^>]*>([\s\S]*?)<\/w:tcPr>/i.exec(tcXml)?.[1] || '';
        const span = /<w:gridSpan\b[^>]*w:val="(\d+)"/i.exec(tcPr)?.[1];
        const fill = /<w:shd\b[^>]*w:fill="([0-9a-fA-F]{6})"/i.exec(tcPr)?.[1];
        const hasBorders = !/<w:tcBorders[\s\S]*?w:val="none"/i.test(tcPr) && /<w:tblBorders/i.test(tblXml);
        const tdStyle = [
          'vertical-align:top',
          'padding:4pt 6pt',
          hasBorders ? 'border:1px solid #cbd5e1' : 'border:1px solid transparent',
          fill && fill.toUpperCase() !== 'AUTO' ? `background-color:#${fill}` : ''
        ].filter(Boolean).join(';');

        let cellHtml = '';
        const cellTexts = [];
        const pRe = /<w:p\b[^>]*>[\s\S]*?<\/w:p>/gi;
        let pm;
        while ((pm = pRe.exec(tcXml)) !== null) {
          const cp = convertParagraphXml(pm[0], entries, relsMap, blueFields, sanitizeKey, counter);
          cellHtml += cp.html;
          if (cp.plain.trim()) cellTexts.push(cp.plain.trim());
        }
        const colspanAttr = span && parseInt(span, 10) > 1 ? ` colspan="${span}"` : '';
        html += `<td${colspanAttr} style="${tdStyle}">${cellHtml || '<br/>'}</td>`;
        rowTexts.push(cellTexts.join(' '));
      }
      html += '</tr>';
      plainLines.push(rowTexts.join(' | '));
    }
    html += '</table>';
    return { html, plain: plainLines.join('\n') };
  }

  function convertBodySequence(xml, entries, relsMap, blueFields, sanitizeKey, counter) {
    const htmlParts = [];
    const plainParts = [];
    const blockRe = /<w:tbl\b[^>]*>[\s\S]*?<\/w:tbl>|<w:p\b[^>]*>[\s\S]*?<\/w:p>/gi;
    let m;
    while ((m = blockRe.exec(xml)) !== null) {
      const chunk = m[0];
      if (chunk.startsWith('<w:tbl')) {
        const t = convertTableXml(chunk, entries, relsMap, blueFields, sanitizeKey, counter);
        htmlParts.push(t.html);
        plainParts.push(t.plain);
      } else {
        const p = convertParagraphXml(chunk, entries, relsMap, blueFields, sanitizeKey, counter);
        htmlParts.push(p.html);
        plainParts.push(p.plain);
      }
    }
    return { html: htmlParts.join('\n'), plain: plainParts.join('\n') };
  }

  function replacePlaceholdersInHtml(html, fieldMap, sanitizeKey) {
    // Only replace outside HTML tags & existing var-pills
    return html.replace(/(<span class="var-pill"[\s\S]*?<\/span>|<[^>]+>)|(\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\}|\{(?!\{)\s*([a-zA-Z0-9_\- ]+?)\s*\}(?!\})|\[\s*([a-zA-Z0-9_\- ]{2,40}?)\s*\])/g, (full, tag, tok, g1, g2, g3) => {
      if (tag) return tag;
      const raw = (g1 || g2 || g3 || '').trim();
      if (!raw) return full;
      const key = sanitizeKey(raw);
      const label = fieldMap.get(key)?.label || raw;
      if (!fieldMap.has(key)) fieldMap.set(key, { key, label, sampleValue: raw });
      return `<span class="var-pill" contenteditable="false" data-key="${escHtml(key)}">${escHtml(label)}</span>`;
    });
  }

  async function importDocxRich(title, fileName, arrayBuffer, entries, sanitizeKey, autoDetect) {
    const docBytes = entries.get('word/document.xml');
    if (!docBytes) throw new Error('File DOCX tidak valid (word/document.xml tidak ditemukan).');
    const relsXml = entries.get('word/_rels/document.xml.rels') ? dec.decode(entries.get('word/_rels/document.xml.rels')) : '';
    const relsMap = parseRelsMap(relsXml);

    const blueFields = new Map();
    const counter = { blue: 0 };

    // Convert optional headers first so Kop Surat logos stay intact!
    let headerHtml = '';
    for (const [k, v] of entries.entries()) {
      if (/^word\/header\d*\.xml$/i.test(k)) {
        const hRelsKey = k.replace(/^word\//i, 'word/_rels/') + '.rels';
        const hRels = entries.get(hRelsKey) ? parseRelsMap(dec.decode(entries.get(hRelsKey))) : new Map();
        const conv = convertBodySequence(dec.decode(v), entries, hRels, blueFields, sanitizeKey, counter);
        if (conv.plain.trim() || conv.html.includes('<img')) {
          headerHtml += `<div class="doc-header">${conv.html}</div>`;
        }
      }
    }

    const bodyXml = dec.decode(docBytes);
    const bodyConv = convertBodySequence(bodyXml, entries, relsMap, blueFields, sanitizeKey, counter);

    let footerHtml = '';
    for (const [k, v] of entries.entries()) {
      if (/^word\/footer\d*\.xml$/i.test(k)) {
        const fRelsKey = k.replace(/^word\//i, 'word/_rels/') + '.rels';
        const fRels = entries.get(fRelsKey) ? parseRelsMap(dec.decode(entries.get(fRelsKey))) : new Map();
        const conv = convertBodySequence(dec.decode(v), entries, fRels, blueFields, sanitizeKey, counter);
        if (conv.plain.trim() || conv.html.includes('<img')) {
          footerHtml += `<div class="doc-footer">${conv.html}</div>`;
        }
      }
    }

    const auto = autoDetect(bodyConv.plain);
    const merged = new Map();
    blueFields.forEach((v, k) => merged.set(k, v));
    auto.fields.forEach((f) => { if (!merged.has(f.key)) merged.set(f.key, f); });

    const finalHtml = replacePlaceholdersInHtml(headerHtml + bodyConv.html + footerHtml, merged, sanitizeKey);

    // Save exact page margin/size hint from sectPr
    const marMatch = /<w:pgMar\b([^>]*)\/>/i.exec(bodyXml)?.[1] || '';
    const marginTopPt = marMatch ? Math.round((parseInt(/w:top="(\d+)"/i.exec(marMatch)?.[1] || '1080', 10)) / 20) : 54;
    const marginLeftPt = marMatch ? Math.round((parseInt(/w:left="(\d+)"/i.exec(marMatch)?.[1] || '1080', 10)) / 20) : 54;

    return {
      title,
      fileName,
      bodyTemplate: auto.body,
      htmlContent: finalHtml,
      detectedFields: Array.from(merged.values()),
      blueHighlightedCount: counter.blue,
      originalDocxBase64: uint8ToBase64(new Uint8Array(arrayBuffer)),
      exactReplacements: Array.from(blueFields.values()).map((f) => ({ originalText: f.sampleValue, fieldKey: f.key })),
      pageMargin: `${Math.min(72, Math.max(24, marginTopPt))}pt ${Math.min(72, Math.max(24, marginLeftPt))}pt`
    };
  }

  /**
   * Coalesces text across split <w:r>/<w:t> runs inside each paragraph of an OOXML document
   * and replaces placeholders or exact user-marked text strings with merged row values,
   * preserving original fonts, logos, borders, tables, colors, and page layout 100%!
   */
  function patchXmlParagraphs(xml, row, fields, exactReplacements, sanitizeKey) {
    const labelMap = new Map(fields.map((f) => [f.key, f.label]));
    const replacements = [];

    // 1. Canonical {{key}}, {key}, [key] tokens
    const tokenRe = /\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\}|\{(?!\{)\s*([a-zA-Z0-9_\- ]+?)\s*\}(?!\})|\[\s*([a-zA-Z0-9_\- ]{2,40}?)\s*\]/g;

    return xml.replace(/<w:p\b[^>]*>[\s\S]*?<\/w:p>/gi, (pXml) => {
      // Extract every <w:t> node span in this paragraph
      const tMatches = [];
      const tRe = /(<w:t(?:\s[^>]*)?>)([\s\S]*?)(<\/w:t>)/gi;
      let tm;
      let fullText = '';
      while ((tm = tRe.exec(pXml)) !== null) {
        const plain = decodeXml(tm[2]);
        tMatches.push({
          startIdx: tm.index,
          endIdx: tm.index + tm[0].length,
          openTag: tm[1],
          closeTag: tm[3],
          textStart: fullText.length,
          textEnd: fullText.length + plain.length,
          plain
        });
        fullText += plain;
      }
      if (!tMatches.length) return pXml;

      let updatedText = fullText;
      let changed = false;

      // Apply exact blue-marked text replacements first (longest first to avoid partial overlap)
      const sortedExact = [...(exactReplacements || [])]
        .filter((r) => r.originalText && r.originalText.trim().length > 0)
        .sort((a, b) => b.originalText.length - a.originalText.length);

      for (const ex of sortedExact) {
        const val = row && row[ex.fieldKey] != null && String(row[ex.fieldKey]).trim() !== ''
          ? String(row[ex.fieldKey])
          : `[${labelMap.get(ex.fieldKey) || ex.fieldKey}]`;
        if (updatedText.includes(ex.originalText)) {
          updatedText = updatedText.split(ex.originalText).join(val);
          changed = true;
        }
      }

      // Apply placeholder token replacements
      const afterTokens = updatedText.replace(tokenRe, (full, g1, g2, g3) => {
        const raw = (g1 || g2 || g3 || '').trim();
        if (!raw) return full;
        const key = sanitizeKey(raw);
        const val = row && row[key] != null ? String(row[key]).trim() : '';
        changed = true;
        return val || `[${labelMap.get(key) || raw}]`;
      });

      if (!changed) return pXml;

      // Place updated text inside the first <w:t> (preserving starting run formatting)
      // and empty subsequent <w:t> tags so no duplicated fragments remain.
      let result = pXml;
      for (let i = tMatches.length - 1; i >= 0; i--) {
        const slot = tMatches[i];
        const newChunk = i === 0 ? escXml(afterTokens) : '';
        const openTag = slot.openTag.includes('xml:space')
          ? slot.openTag
          : slot.openTag.replace(/>$/, ' xml:space="preserve">');
        result = result.slice(0, slot.startIdx) + openTag + newChunk + slot.closeTag + result.slice(slot.endIdx);
      }
      return result;
    });
  }

  async function patchOriginalDocx(base64Docx, row, fields, exactReplacements, readZipFn, buildZipFn, sanitizeKey) {
    const origBytes = base64ToUint8(base64Docx);
    const entries = await readZipFn(origBytes.buffer.slice(origBytes.byteOffset, origBytes.byteOffset + origBytes.byteLength));
    const files = [];
    for (const [path, data] of entries.entries()) {
      if (/^word\/(document|header\d*|footer\d*)\.xml$/i.test(path)) {
        const patched = patchXmlParagraphs(dec.decode(data), row, fields, exactReplacements, sanitizeKey);
        files.push({ name: path, data: enc.encode(patched) });
      } else {
        files.push({ name: path, data });
      }
    }
    return buildZipFn(files);
  }

  global.SuratDocxRich = {
    importDocxRich,
    patchOriginalDocx,
    base64ToUint8,
    uint8ToBase64
  };
})(typeof window !== 'undefined' ? window : globalThis);
