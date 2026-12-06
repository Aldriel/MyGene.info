/*
 * Copyright 2026 Metabolix
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import { BRAND } from '../brand.js'
import { useI18n } from '../i18n/I18nContext.jsx'

const LINK_CLASSES = 'hover:text-indigo-700 hover:underline'

/**
 * Discreet footer: licence at the left, then author and support email centred
 * in the remaining space.
 */
export default function Footer() {
  const { t } = useI18n()

  return (
    <footer className="sticky bottom-0 z-10 border-t border-slate-200 bg-white/95 backdrop-blur">
      <div className="flex items-center gap-[2em] py-2 pl-[1.5em] pr-4 text-[15.6px] text-slate-500">
        <a
          href={BRAND.license}
          target="_blank"
          rel="noreferrer"
          title={t('footer.licenseTitle')}
          className={`whitespace-nowrap ${LINK_CLASSES}`}
        >
          {t('footer.license')}
        </a>
        <div className="flex flex-1 flex-wrap items-center justify-center gap-x-[3em] gap-y-1.5 text-center">
          <p>
            <a href={t('brand.website')} target="_blank" rel="noreferrer" className={LINK_CLASSES}>
              © 2026 {t('brand.title')}
            </a>
            <span aria-hidden="true"> · </span>
            <a href={`mailto:${BRAND.email}`} className={LINK_CLASSES}>
              {BRAND.email}
            </a>
          </p>
          <p className="italic">{t('footer.availability')}</p>
        </div>
      </div>
    </footer>
  )
}
