/*
 * Copyright 2026 Maxime Ethier - Consultant en Bioinformatique/Biocomputing Consultant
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

// @vitest-environment jsdom
import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { GeneNotFoundError } from '../i18n/errors.js'
import { fakeBiothings, RESULT } from '../test/fixtures.js'
import { useGeneSearch } from './useGeneSearch.js'

describe('useGeneSearch', () => {
  it('starts idle and returns the result of a search', async () => {
    fakeBiothings(vi)
    const { result } = renderHook(() => useGeneSearch())
    expect(result.current.status).toBe('idle')

    let found
    await act(async () => {
      found = await result.current.search('brca1', 250)
    })

    expect(result.current.status).toBe('success')
    expect(result.current.result).toBe(found)
    expect(found).toMatchObject({ query: 'BRCA1', gene: { symbol: 'BRCA1' } })
    expect(Date.parse(found.retrievedAt)).not.toBeNaN()
  })

  it('reports an unknown gene', async () => {
    fakeBiothings(vi)
    const { result } = renderHook(() => useGeneSearch())

    await act(() => result.current.search('NOPE1', 100))

    expect(result.current.status).toBe('error')
    expect(result.current.error).toBeInstanceOf(GeneNotFoundError)
  })

  it('ignores a slow search superseded by a newer one', async () => {
    const pending = []
    fakeBiothings(vi, (url, { signal }) => {
      if (url.host !== 'mygene.info') return { body: { total: 0, hits: [] } }
      const symbol = url.searchParams.get('q').replace('symbol:', '')
      return new Promise((resolve, reject) => {
        signal.addEventListener('abort', () => reject(new DOMException('Aborted', 'AbortError')))
        pending.push({ symbol, resolve })
      })
    })
    const { result } = renderHook(() => useGeneSearch())

    let first
    let second
    await act(async () => {
      first = result.current.search('BRCA1', 100)
      second = result.current.search('TP53', 100)
    })
    await act(async () => {
      pending
        .find((p) => p.symbol === 'TP53')
        .resolve({ body: { hits: [{ _id: '7157', symbol: 'TP53' }] } })
      await second
    })

    expect(await first).toBeNull()
    expect(result.current.result.gene.symbol).toBe('TP53')
  })

  it('drops a finished search that was reset while the variants were read', async () => {
    const { result } = renderHook(() => useGeneSearch())
    vi.stubGlobal(
      'fetch',
      vi.fn(async (input) => {
        const url = new URL(input)
        if (url.host === 'mygene.info') {
          return {
            ok: true,
            status: 200,
            json: async () => ({ hits: [{ _id: '672', symbol: 'BRCA1' }] }),
          }
        }
        return {
          ok: true,
          status: 200,
          json: async () => {
            result.current.reset()
            return { total: 0, hits: [] }
          },
        }
      }),
    )

    let found
    await act(async () => {
      found = await result.current.search('BRCA1', 100)
    })

    expect(found).toBeNull()
    expect(result.current.status).toBe('idle')
  })

  it('shows an opened result and resets', () => {
    const { result } = renderHook(() => useGeneSearch())

    act(() => result.current.showResult(RESULT))
    expect(result.current).toMatchObject({ status: 'success', result: RESULT })

    act(() => result.current.reset())
    expect(result.current).toMatchObject({ status: 'idle', result: null, error: null })
  })
})
