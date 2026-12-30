/* Pure zero-dependency ZIP + DOCX + XLSX + CSV engine for SuratMasal Web.
 * Supports reading DEFLATE/STORE .docx & .xlsx via native DecompressionStream,
 * and writing valid STORE .xlsx, .docx, and .zip archives 100% offline.
 */
(function (global) {
  'use strict';

  const encoder = new TextEncoder();
  const decoder = new TextDecoder('utf-8');

  // CRC32 lookup table for ZIP headers
  const CRC_TABLE = new Uint32Array(256);
  for (let i = 0; i < 256; i++) {
    let c = i;
    for (let j = 0; j < 8; j++) {
      c = (c & 1) ? (0xEDB88320 ^ (c >>> 1)) : (c >>> 1);
    }
    CRC_TABLE[i] = c >>> 0;
  }

  function crc32(bytes) {
    let crc = 0xFFFFFFFF;
    for (let i = 0; i < bytes.length; i++) {
      crc = CRC_TABLE[(crc ^ bytes[i]) & 0xFF] ^ (crc >>> 8);
    }
    return (crc ^ 0xFFFFFFFF) >>> 0;
  }

  function escapeXml(str) {
    return String(str ?? '').replace(/[&<>"']/g, (ch) => {
      switch (ch) {
        case '&': return '&amp;';
        case '<': return '&lt;';
        case '>': return '&gt;';
        case '"': return '&quot;';
        case "'": return '&apos;';
        default: return ch;
      }
    });
  }

  function sanitizeKey(raw) {
    const k = String(raw ?? '')
      .trim()
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '_')
      .replace(/^_+|_+$/g, '');
    return k || 'kolom_' + (Date.now() % 1000);
  }

  function keyToLabel(key) {
    return String(key ?? '')
      .split('_')
      .filter(Boolean)
      .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
      .join(' ') || 'Kolom';
  }

  function colIndexToLetter(index) {
    let n = index + 1;
    let out = '';
    while (n > 0) {
      const rem = (n - 1) % 26;
      out = String.fromCharCode(65 + rem) + out;
      n = Math.floor((n - 1) / 26);
    }
    return out;
  }

  function colRefToIndex(ref) {
    let res = 0;
    for (let i = 0; i < ref.length; i++) {
      const code = ref.charCodeAt(i);
      if (code >= 65 && code <= 90) {
        res = res * 26 + (code - 64);
      } else if (code >= 97 && code <= 122) {
        res = res * 26 + (code - 96);
      } else {
        break;
      }
    }
    return Math.max(0, res - 1);
  }

  // ---------- Pure JS ZIP Writer (STORE method 0 — zero dependency, universal) ----------
  function buildZip(files) {
    const localParts = [];
    const centralParts = [];
    let offset = 0;

    for (const file of files) {
      const nameBytes = encoder.encode(file.name);
      const dataBytes = file.data instanceof Uint8Array ? file.data : encoder.encode(file.data);
      const crc = crc32(dataBytes);
      const size = dataBytes.length;

      // Local file header (30 bytes + name)
      const localHeader = new Uint8Array(30 + nameBytes.length);
      const lv = new DataView(localHeader.buffer);
      lv.setUint32(0, 0x04034B50, true); // signature
      lv.setUint16(4, 20, true);         // version needed
      lv.setUint16(6, 0x0800, true);     // UTF-8 flag
      lv.setUint16(8, 0, true);          // method: STORE
      lv.setUint16(10, 0, true);         // mod time
      lv.setUint16(12, 0x5421, true);    // mod date
      lv.setUint32(14, crc, true);
      lv.setUint32(18, size, true);
      lv.setUint32(22, size, true);
      lv.setUint16(26, nameBytes.length, true);
      lv.setUint16(28, 0, true);
      localHeader.set(nameBytes, 30);

      localParts.push(localHeader, dataBytes);

      // Central directory header (46 bytes + name)
      const central = new Uint8Array(46 + nameBytes.length);
      const cv = new DataView(central.buffer);
      cv.setUint32(0, 0x02014B50, true); // signature
      cv.setUint16(4, 20, true);         // version made by
      cv.setUint16(6, 20, true);         // version needed
      cv.setUint16(8, 0x0800, true);     // UTF-8
      cv.setUint16(10, 0, true);         // method: STORE
      cv.setUint16(12, 0, true);
      cv.setUint16(14, 0x5421, true);
      cv.setUint32(16, crc, true);
      cv.setUint32(20, size, true);
      cv.setUint32(24, size, true);
      cv.setUint16(28, nameBytes.length, true);
      cv.setUint16(30, 0, true);
      cv.setUint16(32, 0, true);
      cv.setUint16(34, 0, true);
      cv.setUint16(36, 0, true);
      cv.setUint32(38, 0, true);
      cv.setUint32(42, offset, true);
      central.set(nameBytes, 46);
      centralParts.push(central);

      offset += localHeader.length + dataBytes.length;
    }

    const centralSize = centralParts.reduce((s, p) => s + p.length, 0);
    const eocd = new Uint8Array(22);
    const ev = new DataView(eocd.buffer);
    ev.setUint32(0, 0x06054B50, true);
    ev.setUint16(4, 0, true);
    ev.setUint16(6, 0, true);
    ev.setUint16(8, files.length, true);
    ev.setUint16(10, files.length, true);
    ev.setUint32(12, centralSize, true);
    ev.setUint32(16, offset, true);
    ev.setUint16(20, 0, true);

    const totalLen = offset + centralSize + eocd.length;
    const result = new Uint8Array(totalLen);
    let pos = 0;
    for (const part of localParts) { result.set(part, pos); pos += part.length; }
    for (const part of centralParts) { result.set(part, pos); pos += part.length; }
    result.set(eocd, pos);
    return result;
  }

  // ---------- Pure JS ZIP Reader (supports STORE & DEFLATE via DecompressionStream) ----------
  async function inflateRaw(compressedBytes) {
    if (typeof DecompressionStream === 'undefined') {
      throw new Error('Browser tidak mendukung DecompressionStream untuk membuka file terkompresi.');
    }
    const ds = new DecompressionStream('deflate-raw');
    const writer = ds.writable.getWriter();
    writer.write(compressedBytes);
    writer.close();
    const reader = ds.readable.getReader();
    const chunks = [];
    let total = 0;
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      chunks.push(value);
      total += value.length;
    }
    const out = new Uint8Array(total);
    let pos = 0;
    for (const c of chunks) { out.set(c, pos); pos += c.length; }
    return out;
  }

  async function readZip(arrayBuffer) {
    const bytes = new Uint8Array(arrayBuffer);
    const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength);

    // Find End of Central Directory (search backwards up to 64KB)
    let eocdPos = -1;
    const startSearch = Math.max(0, bytes.length - 65558);
    for (let i = bytes.length - 22; i >= startSearch; i--) {
      if (view.getUint32(i, true) === 0x06054B50) {
        eocdPos = i;
        break;
      }
    }
    if (eocdPos < 0) throw new Error('File arsip ZIP/DOCX/XLSX tidak valid.');

    const totalEntries = view.getUint16(eocdPos + 10, true);
    let cdOffset = view.getUint32(eocdPos + 16, true);
    const entries = new Map();

    for (let i = 0; i < totalEntries; i++) {
      if (view.getUint32(cdOffset, true) !== 0x02014B50) break;
      const method = view.getUint16(cdOffset + 10, true);
      const compSize = view.getUint32(cdOffset + 20, true);
      const nameLen = view.getUint16(cdOffset + 28, true);
      const extraLen = view.getUint16(cdOffset + 30, true);
      const commentLen = view.getUint16(cdOffset + 32, true);
      const localOffset = view.getUint32(cdOffset + 42, true);
      const name = decoder.decode(bytes.subarray(cdOffset + 46, cdOffset + 46 + nameLen));

      const localNameLen = view.getUint16(localOffset + 26, true);
      const localExtraLen = view.getUint16(localOffset + 28, true);
      const dataStart = localOffset + 30 + localNameLen + localExtraLen;
      const compData = bytes.subarray(dataStart, dataStart + compSize);

      if (!name.endsWith('/')) {
        let data;
        if (method === 0) {
          data = compData;
        } else if (method === 8) {
          data = await inflateRaw(compData);
        } else {
          throw new Error('Metode kompresi ZIP tidak didukung: ' + method);
        }
        entries.set(name.toLowerCase(), data);
      }

      cdOffset += 46 + nameLen + extraLen + commentLen;
    }
    return entries;
  }

  // ---------- XML Entity Decoder (works in both browser and Node) ----------
  function decodeXmlEntities(str) {
    return String(str ?? '')
      .replace(/&lt;/g, '<')
      .replace(/&gt;/g, '>')
      .replace(/&quot;/g, '"')
      .replace(/&apos;/g, "'")
      .replace(/&#x([0-9a-fA-F]+);/g, (_, hex) => String.fromCodePoint(parseInt(hex, 16)))
      .replace(/&#(\d+);/g, (_, dec) => String.fromCodePoint(parseInt(dec, 10)))
      .replace(/&amp;/g, '&');
  }

  function isBlueHex(raw) {
    const hex = String(raw ?? '').trim().replace(/^#/, '').toUpperCase();
    if (hex.length !== 6 || hex === 'AUTO' || hex === 'FFFFFF' || hex === '000000') return false;
    const r = parseInt(hex.slice(0, 2), 16);
    const g = parseInt(hex.slice(2, 4), 16);
    const b = parseInt(hex.slice(4, 6), 16);
    if (Number.isNaN(r) || Number.isNaN(g) || Number.isNaN(b)) return false;
    return b >= 140 && (b - r) >= 25;
  }

  // ---------- Placeholder Auto-Detection ----------
  function autoDetectPlaceholders(text) {
    const discovered = new Map();
    let updated = String(text ?? '');

    updated = updated.replace(/\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\}/g, (_, raw) => {
      const clean = raw.trim();
      const key = sanitizeKey(clean);
      if (!discovered.has(key)) discovered.set(key, { key, label: keyToLabel(key), sampleValue: clean });
      return `{{${key}}}`;
    });

    updated = updated.replace(/\{(?!\{)\s*([a-zA-Z0-9_\- ]+?)\s*\}(?!\})/g, (_, raw) => {
      const clean = raw.trim();
      const key = sanitizeKey(clean);
      if (!discovered.has(key)) discovered.set(key, { key, label: keyToLabel(clean), sampleValue: clean });
      return `{{${key}}}`;
    });

    updated = updated.replace(/\[\s*([a-zA-Z0-9_\- ]{2,40}?)\s*\]/g, (_, raw) => {
      const clean = raw.trim();
      const key = sanitizeKey(clean);
      if (!discovered.has(key)) discovered.set(key, { key, label: keyToLabel(clean), sampleValue: clean });
      return `{{${key}}}`;
    });

    let blankIdx = 1;
    updated = updated.replace(/_{3,}/g, () => {
      const key = 'isian_' + blankIdx;
      const label = 'Isian ' + blankIdx;
      blankIdx++;
      if (!discovered.has(key)) discovered.set(key, { key, label, sampleValue: '' });
      return `{{${key}}}`;
    });

    return { body: updated, fields: Array.from(discovered.values()) };
  }

  function mergeText(template, row, fields, fallbackToTag = true) {
    const labelMap = new Map((fields || []).map((f) => [f.key, f.label]));
    return String(template ?? '').replace(/\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\}/g, (_, raw) => {
      const key = sanitizeKey(raw);
      const val = row && row[key] != null ? String(row[key]).trim() : '';
      if (val) return val;
      return fallbackToTag ? `[${labelMap.get(key) || keyToLabel(key)}]` : '';
    });
  }

  // ---------- Template Importer (.docx, .html, .txt) ----------
  async function importTemplateFile(fileName, arrayBuffer) {
    const lower = fileName.toLowerCase();
    const bytes = new Uint8Array(arrayBuffer);
    const title = fileName
      .replace(/\.[^.]+$/, '')
      .replace(/[_\-]+/g, ' ')
      .trim()
      .replace(/^./, (c) => c.toUpperCase()) || 'Template Surat Baru';

    const isZip = lower.endsWith('.docx') || (bytes.length >= 4 && bytes[0] === 0x50 && bytes[1] === 0x4B);
    if (isZip) {
      if (global.SuratDocxRich) {
        const entries = await readZip(arrayBuffer);
        return global.SuratDocxRich.importDocxRich(title, fileName, arrayBuffer, entries, sanitizeKey, autoDetectPlaceholders);
      }
      return parseDocx(title, fileName, arrayBuffer);
    }
    const text = decoder.decode(bytes).replace(/^\uFEFF/, '');
    if (lower.endsWith('.html') || lower.endsWith('.htm')) {
      return parseHtml(title, fileName, text);
    }
    const res = autoDetectPlaceholders(text.replace(/\r\n/g, '\n').trim());
    return { title, fileName, bodyTemplate: res.body, detectedFields: res.fields, blueHighlightedCount: 0 };
  }

  async function parseDocx(title, fileName, arrayBuffer) {
    const entries = await readZip(arrayBuffer);
    const docBytes = entries.get('word/document.xml');
    if (!docBytes) throw new Error('File DOCX tidak memiliki word/document.xml yang valid.');
    const xml = decoder.decode(docBytes);

    const blueFields = new Map();
    let blueCount = 0;
    const paragraphs = [];

    const pRegex = /<w:p\b[^>]*>([\s\S]*?)<\/w:p>/gi;
    const rRegex = /<w:r\b[^>]*>([\s\S]*?)<\/w:r>/gi;
    let pm;
    while ((pm = pRegex.exec(xml)) !== null) {
      const pContent = pm[1];
      let pText = '';
      let rm;
      rRegex.lastIndex = 0;
      while ((rm = rRegex.exec(pContent)) !== null) {
        const rContent = rm[1];
        const rPrMatch = /<w:rPr\b[^>]*>([\s\S]*?)<\/w:rPr>/i.exec(rContent);
        let runIsBlue = false;
        if (rPrMatch) {
          const rPr = rPrMatch[1];
          const hlMatch = /<w:highlight\b[^>]*w:val="([^"]+)"/i.exec(rPr);
          if (hlMatch && ['blue', 'darkblue', 'cyan', 'darkcyan'].includes(hlMatch[1].toLowerCase())) {
            runIsBlue = true;
          }
          const shdMatch = /<w:shd\b[^>]*w:fill="([^"]+)"/i.exec(rPr);
          if (shdMatch && isBlueHex(shdMatch[1])) runIsBlue = true;
          const colorMatch = /<w:color\b[^>]*w:val="([^"]+)"/i.exec(rPr);
          if (colorMatch && isBlueHex(colorMatch[1])) runIsBlue = true;
        }

        // Gather w:t, w:tab, w:br
        let txt = '';
        const tokenRegex = /<w:t(?:\s[^>]*)?>([\s\S]*?)<\/w:t>|<w:tab\s*\/>|<w:br\s*\/>/gi;
        let tm;
        while ((tm = tokenRegex.exec(rContent)) !== null) {
          if (tm[0].startsWith('<w:tab')) txt += '\t';
          else if (tm[0].startsWith('<w:br')) txt += '\n';
          else txt += decodeXmlEntities(tm[1]);
        }

        if (runIsBlue && txt.trim().length >= 2 && txt.trim().length <= 60 && !txt.includes('{{')) {
          const trimmed = txt.trim();
          const leading = txt.match(/^\s*/)[0];
          const trailing = txt.match(/\s*$/)[0];
          const key = sanitizeKey(trimmed);
          if (!blueFields.has(key)) blueFields.set(key, { key, label: trimmed, sampleValue: trimmed });
          pText += `${leading}{{${key}}}${trailing}`;
          blueCount++;
        } else {
          pText += txt;
        }
      }
      paragraphs.push(pText);
    }

    const rawBody = paragraphs.join('\n').trim();
    const auto = autoDetectPlaceholders(rawBody);
    const merged = new Map();
    blueFields.forEach((v, k) => merged.set(k, v));
    auto.fields.forEach((f) => { if (!merged.has(f.key)) merged.set(f.key, f); });

    return {
      title,
      fileName,
      bodyTemplate: auto.body,
      detectedFields: Array.from(merged.values()),
      blueHighlightedCount: blueCount
    };
  }

  function parseHtml(title, fileName, html) {
    const blueFields = new Map();
    let blueCount = 0;
    let text = String(html ?? '')
      .replace(/<style[\s\S]*?<\/style>/gi, '')
      .replace(/<script[\s\S]*?<\/script>/gi, '');

    text = text.replace(/<(span|mark)[^>]*?(?:blue|#[0-9a-fA-F]{6})[^>]*?>([\s\S]*?)<\/\1>/gi, (_, __, inner) => {
      const clean = inner.replace(/<[^>]+>/g, '').trim();
      if (clean.length >= 2 && clean.length <= 60 && !clean.includes('{{')) {
        const key = sanitizeKey(clean);
        if (!blueFields.has(key)) blueFields.set(key, { key, label: clean, sampleValue: clean });
        blueCount++;
        return `{{${key}}}`;
      }
      return clean;
    });

    text = text.replace(/<mark[^>]*>([\s\S]*?)<\/mark>/gi, (_, inner) => {
      const clean = inner.replace(/<[^>]+>/g, '').trim();
      if (clean.length >= 2 && clean.length <= 60 && !clean.includes('{{')) {
        const key = sanitizeKey(clean);
        if (!blueFields.has(key)) blueFields.set(key, { key, label: clean, sampleValue: clean });
        blueCount++;
        return `{{${key}}}`;
      }
      return clean;
    });

    const plain = decodeXmlEntities(
      text
        .replace(/<br\s*\/?>/gi, '\n')
        .replace(/<\/p>|<\/div>|<\/tr>|<\/li>|<\/h[1-6]>/gi, '\n')
        .replace(/<[^>]+>/g, '')
        .replace(/&nbsp;/g, ' ')
    ).replace(/\n{3,}/g, '\n\n').trim();

    const auto = autoDetectPlaceholders(plain);
    const merged = new Map();
    blueFields.forEach((v, k) => merged.set(k, v));
    auto.fields.forEach((f) => { if (!merged.has(f.key)) merged.set(f.key, f); });

    return { title, fileName, bodyTemplate: auto.body, detectedFields: Array.from(merged.values()), blueHighlightedCount: blueCount };
  }

  // ---------- Excel (.xlsx) & CSV Writer ----------
  function buildXlsxBytes(fields, rows, includeSampleIfEmpty = true) {
    const headers = fields.map((f) => f.label || f.key);
    let dataRows;
    if (rows && rows.length > 0) {
      dataRows = rows.map((row) => fields.map((f) => String(row[f.key] ?? '')));
    } else if (includeSampleIfEmpty) {
      dataRows = [fields.map((f) => f.sampleValue || `Contoh ${f.label}`)];
    } else {
      dataRows = [];
    }

    const stringList = [];
    const stringIdx = new Map();
    const intern = (val) => {
      const s = String(val ?? '');
      if (stringIdx.has(s)) return stringIdx.get(s);
      const id = stringList.length;
      stringList.push(s);
      stringIdx.set(s, id);
      return id;
    };

    headers.forEach(intern);
    dataRows.forEach((r) => r.forEach(intern));

    const maxCols = Math.max(1, headers.length);
    const lastCol = colIndexToLetter(maxCols - 1);
    const lastRow = Math.max(1, dataRows.length + 1);

    const colsXml = headers.length
      ? '<cols>' + headers.map((h, i) => {
          const maxLen = Math.max(h.length, ...dataRows.map((r) => (r[i] || '').length), 12);
          const w = Math.min(48, Math.max(14, maxLen + 6));
          return `<col min="${i + 1}" max="${i + 1}" width="${w}" customWidth="1"/>`;
        }).join('') + '</cols>'
      : '';

    const headerCells = headers.map((h, i) => `<c r="${colIndexToLetter(i)}1" t="s" s="1"><v>${intern(h)}</v></c>`).join('');
    const bodyRowsXml = dataRows.map((r, rIdx) => {
      const rn = rIdx + 2;
      const cells = r.map((v, cIdx) => `<c r="${colIndexToLetter(cIdx)}${rn}" t="s" s="2"><v>${intern(v)}</v></c>`).join('');
      return `<row r="${rn}" ht="21" customHeight="1">${cells}</row>`;
    }).join('');

    const sheetXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>`
      + `<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">`
      + `<dimension ref="A1:${lastCol}${lastRow}"/>`
      + `<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>`
      + `<sheetFormatPr defaultRowHeight="20"/>${colsXml}<sheetData>`
      + `<row r="1" ht="26" customHeight="1">${headerCells}</row>${bodyRowsXml}</sheetData>`
      + `<autoFilter ref="A1:${lastCol}${lastRow}"/></worksheet>`;

    const sstXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>`
      + `<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${stringList.length}" uniqueCount="${stringList.length}">`
      + stringList.map((s) => `<si><t xml:space="preserve">${escapeXml(s)}</t></si>`).join('')
      + `</sst>`;

    const stylesXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><color rgb="FF0F172A"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF1D4ED8"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFCBD5E1"/></left>
      <right style="thin"><color rgb="FFCBD5E1"/></right>
      <top style="thin"><color rgb="FFCBD5E1"/></top>
      <bottom style="thin"><color rgb="FFCBD5E1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="3">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center" wrapText="1"/></xf>
  </cellXfs>
</styleSheet>`;

    const workbookXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="Data Surat" sheetId="1" r:id="rId1"/></sheets>
</workbook>`;

    const wbRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>
</Relationships>`;

    const rootRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>`;

    const contentTypes = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>
</Types>`;

    return buildZip([
      { name: '[Content_Types].xml', data: contentTypes },
      { name: '_rels/.rels', data: rootRels },
      { name: 'xl/workbook.xml', data: workbookXml },
      { name: 'xl/_rels/workbook.xml.rels', data: wbRels },
      { name: 'xl/styles.xml', data: stylesXml },
      { name: 'xl/sharedStrings.xml', data: sstXml },
      { name: 'xl/worksheets/sheet1.xml', data: sheetXml }
    ]);
  }

  function buildCsvString(fields, rows, includeSampleIfEmpty = true, delimiter = ';') {
    const esc = (v) => {
      const s = String(v ?? '');
      return (s.includes(delimiter) || s.includes('"') || s.includes('\n') || s.includes('\r'))
        ? `"${s.replace(/"/g, '""')}"`
        : s;
    };
    const header = fields.map((f) => esc(f.label || f.key)).join(delimiter);
    const dataRows = (rows && rows.length > 0)
      ? rows.map((r) => fields.map((f) => esc(r[f.key] ?? '')).join(delimiter))
      : includeSampleIfEmpty
        ? [fields.map((f) => esc(f.sampleValue || `Contoh ${f.label}`)).join(delimiter)]
        : [];
    return '\uFEFF' + [header, ...dataRows].join('\r\n');
  }

  // ---------- Excel (.xlsx) & CSV Reader ----------
  async function readSpreadsheetFile(fileName, arrayBuffer) {
    const bytes = new Uint8Array(arrayBuffer);
    const lower = fileName.toLowerCase();
    const isZip = lower.endsWith('.xlsx') || (bytes.length >= 4 && bytes[0] === 0x50 && bytes[1] === 0x4B);
    if (isZip) return parseXlsx(fileName, arrayBuffer);
    return parseCsv(fileName, decoder.decode(bytes).replace(/^\uFEFF/, ''));
  }

  async function parseXlsx(fileName, arrayBuffer) {
    const entries = await readZip(arrayBuffer);
    const sstBytes = entries.get('xl/sharedstrings.xml');
    const sharedStrings = [];
    if (sstBytes) {
      const sstXml = decoder.decode(sstBytes);
      const siRegex = /<si\b[^>]*>([\s\S]*?)<\/si>/gi;
      let sm;
      while ((sm = siRegex.exec(sstXml)) !== null) {
        let val = '';
        const tRegex = /<t(?:\s[^>]*)?>([\s\S]*?)<\/t>/gi;
        let tm;
        while ((tm = tRegex.exec(sm[1])) !== null) val += decodeXmlEntities(tm[1]);
        sharedStrings.push(val);
      }
    }

    let sheetBytes = entries.get('xl/worksheets/sheet1.xml');
    if (!sheetBytes) {
      for (const [k, v] of entries.entries()) {
        if (k.startsWith('xl/worksheets/sheet') && k.endsWith('.xml')) { sheetBytes = v; break; }
      }
    }
    if (!sheetBytes) throw new Error('File Excel tidak memiliki sheet yang valid.');

    const xml = decoder.decode(sheetBytes);
    const grid = [];
    const rowRegex = /<row\b[^>]*>([\s\S]*?)<\/row>/gi;
    const cellRegex = /<c\b([^>]*)>([\s\S]*?)<\/c>/gi;
    let rm;
    while ((rm = rowRegex.exec(xml)) !== null) {
      const rowMap = new Map();
      let colIdx = -1;
      let maxIdx = -1;
      let cm;
      cellRegex.lastIndex = 0;
      while ((cm = cellRegex.exec(rm[1])) !== null) {
        const attrs = cm[1];
        const body = cm[2];
        const refMatch = /r="([A-Za-z]+\d+)"/.exec(attrs);
        colIdx = refMatch ? colRefToIndex(refMatch[1]) : colIdx + 1;
        const typeMatch = /t="([^"]+)"/.exec(attrs);
        const type = typeMatch ? typeMatch[1] : '';

        let resolved = '';
        if (type === 'inlineStr') {
          const tM = /<t(?:\s[^>]*)?>([\s\S]*?)<\/t>/i.exec(body);
          resolved = tM ? decodeXmlEntities(tM[1]) : '';
        } else {
          const vM = /<v[^>]*>([\s\S]*?)<\/v>/i.exec(body);
          const rawVal = vM ? decodeXmlEntities(vM[1]).trim() : '';
          if (type === 's') resolved = sharedStrings[parseInt(rawVal, 10)] ?? '';
          else if (type === 'b') resolved = rawVal === '1' ? 'TRUE' : 'FALSE';
          else resolved = rawVal;
        }
        rowMap.set(colIdx, String(resolved).trim());
        if (colIdx > maxIdx) maxIdx = colIdx;
      }
      if (maxIdx >= 0) {
        const arr = [];
        for (let i = 0; i <= maxIdx; i++) arr.push(rowMap.get(i) ?? '');
        if (arr.some((c) => c !== '')) grid.push(arr);
      }
    }

    if (grid.length === 0) return { fileName, headers: [], rows: [] };
    const maxCols = Math.max(...grid.map((r) => r.length));
    const norm = grid.map((r) => r.length < maxCols ? [...r, ...Array(maxCols - r.length).fill('')] : r);
    const headers = norm[0].map((h, i) => h || `Kolom ${i + 1}`);
    return { fileName, headers, rows: norm.slice(1) };
  }

  function parseCsv(fileName, content) {
    const text = String(content ?? '').replace(/\r\n/g, '\n').replace(/\r/g, '\n');
    const firstLine = text.split('\n').find((l) => l.trim().length > 0) || '';
    const count = (ch) => (firstLine.split(ch).length - 1);
    const delimiter = fileName.toLowerCase().endsWith('.tsv')
      ? '\t'
      : (count(';') >= count(',') && firstLine.includes(';'))
        ? ';'
        : (count('\t') > count(','))
          ? '\t'
          : ',';

    const rows = [];
    let row = [];
    let field = '';
    let inQuotes = false;
    for (let i = 0; i < text.length; i++) {
      const ch = text[i];
      if (inQuotes) {
        if (ch === '"') {
          if (i + 1 < text.length && text[i + 1] === '"') { field += '"'; i++; }
          else inQuotes = false;
        } else {
          field += ch;
        }
      } else if (ch === '"') {
        inQuotes = true;
      } else if (ch === delimiter) {
        row.push(field.trim());
        field = '';
      } else if (ch === '\n') {
        row.push(field.trim());
        field = '';
        if (row.some((c) => c !== '')) rows.push(row);
        row = [];
      } else {
        field += ch;
      }
    }
    if (field.length > 0 || row.length > 0) {
      row.push(field.trim());
      if (row.some((c) => c !== '')) rows.push(row);
    }

    if (rows.length === 0) return { fileName, headers: [], rows: [] };
    const maxCols = Math.max(...rows.map((r) => r.length));
    const norm = rows.map((r) => r.length < maxCols ? [...r, ...Array(maxCols - r.length).fill('')] : r);
    const headers = norm[0].map((h, i) => h || `Kolom ${i + 1}`);
    return { fileName, headers, rows: norm.slice(1) };
  }

  // ---------- DOCX & Bulk ZIP Writer ----------
  function buildDocxBytes(project, row) {
    const mergedBody = mergeText(project.bodyTemplate, row, project.fields, true);
    const fontName = project.fontStyle === 'serif' ? 'Georgia' : 'Calibri';

    let body = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>`
      + `<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>`;

    if (project.letterheadTitle && project.letterheadTitle.trim()) {
      body += `<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:after="40"/></w:pPr>`
        + `<w:r><w:rPr><w:rFonts w:ascii="${fontName}" w:hAnsi="${fontName}"/><w:b/><w:sz w:val="28"/><w:color w:val="0F172A"/></w:rPr>`
        + `<w:t>${escapeXml(project.letterheadTitle.toUpperCase())}</w:t></w:r></w:p>`;
      if (project.letterheadSubtitle && project.letterheadSubtitle.trim()) {
        body += `<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:after="40"/></w:pPr>`
          + `<w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:b/><w:sz w:val="20"/><w:color w:val="1D4ED8"/></w:rPr>`
          + `<w:t>${escapeXml(project.letterheadSubtitle)}</w:t></w:r></w:p>`;
      }
      if (project.letterheadAddress && project.letterheadAddress.trim()) {
        body += `<w:p><w:pPr><w:jc w:val="center"/><w:pBdr><w:bottom w:val="single" w:sz="12" w:space="6" w:color="0F172A"/></w:pBdr><w:spacing w:after="240"/></w:pPr>`
          + `<w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:sz w:val="17"/><w:color w:val="475569"/></w:rPr>`
          + `<w:t>${escapeXml(project.letterheadAddress)}</w:t></w:r></w:p>`;
      }
    }

    for (const line of mergedBody.split('\n')) {
      body += `<w:p><w:pPr><w:spacing w:after="60" w:line="280" w:lineRule="auto"/></w:pPr>`
        + `<w:r><w:rPr><w:rFonts w:ascii="${fontName}" w:hAnsi="${fontName}"/><w:sz w:val="22"/><w:color w:val="0F172A"/></w:rPr>`
        + `<w:t xml:space="preserve">${escapeXml(line)}</w:t></w:r></w:p>`;
    }

    body += `<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080"/></w:sectPr></w:body></w:document>`;

    const contentTypes = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>`;

    const rels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>`;

    return buildZip([
      { name: '[Content_Types].xml', data: contentTypes },
      { name: '_rels/.rels', data: rels },
      { name: 'word/document.xml', data: body }
    ]);
  }

  function buildBulkDocxZip(project) {
    const primaryKey = (project.fields.find((f) => /nama|penerima|pic/.test(f.key)) || project.fields[0])?.key;
    const rows = project.rows.length > 0 ? project.rows : [{}];
    const files = rows.map((row, idx) => {
      const raw = (primaryKey && row[primaryKey]) ? row[primaryKey] : `Surat_${idx + 1}`;
      const safe = String(raw).replace(/[^a-zA-Z0-9_\- ]/g, '').trim().replace(/\s+/g, '_').slice(0, 40) || `Surat_${idx + 1}`;
      const num = String(idx + 1).padStart(3, '0');
      return { name: `${num}_${safe}.docx`, data: buildDocxBytes(project, row) };
    });
    return buildZip(files);
  }

  async function buildDocxBytesSmart(project, row) {
    if (project.originalDocxBase64 && project.useExactDocx !== false && global.SuratDocxRich) {
      return global.SuratDocxRich.patchOriginalDocx(
        project.originalDocxBase64,
        row,
        project.fields || [],
        project.exactReplacements || [],
        readZip,
        buildZip,
        sanitizeKey
      );
    }
    return buildDocxBytes(project, row);
  }

  async function buildBulkDocxZipSmart(project) {
    const primaryKey = (project.fields.find((f) => /nama|penerima|pic/.test(f.key)) || project.fields[0])?.key;
    const rows = project.rows.length > 0 ? project.rows : [{}];
    const files = [];
    for (let idx = 0; idx < rows.length; idx++) {
      const row = rows[idx];
      const raw = (primaryKey && row[primaryKey]) ? row[primaryKey] : `Surat_${idx + 1}`;
      const safe = String(raw).replace(/[^a-zA-Z0-9_\- ]/g, '').trim().replace(/\s+/g, '_').slice(0, 40) || `Surat_${idx + 1}`;
      const num = String(idx + 1).padStart(3, '0');
      const data = await buildDocxBytesSmart(project, row);
      files.push({ name: `${num}_${safe}.docx`, data });
    }
    return buildZip(files);
  }

  global.SuratEngine = {
    sanitizeKey,
    keyToLabel,
    colIndexToLetter,
    autoDetectPlaceholders,
    mergeText,
    importTemplateFile,
    buildXlsxBytes,
    buildCsvString,
    readSpreadsheetFile,
    buildDocxBytes,
    buildBulkDocxZip,
    buildDocxBytesSmart,
    buildBulkDocxZipSmart,
    readZip,
    buildZip
  };
})(typeof window !== 'undefined' ? window : globalThis);
