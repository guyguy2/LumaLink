#!/usr/bin/env python3
"""
Deterministic offline puzzle pack and daily challenge generator for Luma Link.

Generates:
  - 300 pack levels across 6 packs (5x5..10x10, 50 levels each), sorted by difficulty
  - 365 daily pool levels across mixed sizes (6x6: 75, 7x7: 110, 8x8: 110, 9x9: 70)

Every generated puzzle is verified by an exact Broken-Profile (Plug) DP solver to satisfy:
  1. Exact 1 unique full-board Numberlink solution (solution_count == 1)
  2. Zero 2x2 same-color blocks in its unique solution
  3. Zero adjacent same-color endpoints (Manhattan distance >= 2, path length >= 3)
  4. Healthy pair counts (<= 12 colors)
  5. Zero duplicates across all 665 puzzles (canonicalized by endpoint-pair geometry)
"""

from __future__ import annotations

import json
import math
import random
import sys
import time
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set, Tuple

SEED = 20260401

PACK_SPECS: List[Tuple[str, int, int, int, int]] = [
    # (pack_id, grid_size, level_count, min_pairs, max_pairs)
    ("pack_5x5", 5, 50, 4, 5),
    ("pack_6x6", 6, 50, 5, 6),
    ("pack_7x7", 7, 50, 6, 7),
    ("pack_8x8", 8, 50, 7, 9),
    ("pack_9x9", 9, 50, 8, 10),
    ("pack_10x10", 10, 50, 9, 12),
]

DAILY_SPECS: List[Tuple[int, int, int, int]] = [
    # (grid_size, count, min_pairs, max_pairs)
    (6, 75, 5, 6),
    (7, 110, 6, 7),
    (8, 110, 7, 9),
    (9, 70, 8, 10),
]

DIRS = ((-1, 0), (1, 0), (0, -1), (0, 1))
MASK5 = 31


def _canonicalize(state: int, k: int, n_slots: int) -> int:
    """Relabel uncolored plug IDs (> k) to k+1, k+2, ... in order of first appearance."""
    mapping: Dict[int, int] = {}
    next_id = k + 1
    out = 0
    for i in range(n_slots):
        shift = i * 5
        v = (state >> shift) & MASK5
        if v > k:
            mapped = mapping.get(v)
            if mapped is None:
                mapped = next_id
                mapping[v] = mapped
                next_id += 1
            v = mapped
        out |= v << shift
    return out


def _replace_and_canonicalize(state: int, old_v: int, new_v: int, k: int, n_slots: int) -> int:
    """Replace all occurrences of old_v with new_v and canonicalize uncolored labels."""
    mapping: Dict[int, int] = {}
    next_id = k + 1
    out = 0
    for i in range(n_slots):
        shift = i * 5
        v = (state >> shift) & MASK5
        if v == old_v:
            v = new_v
        if v > k:
            mapped = mapping.get(v)
            if mapped is None:
                mapped = next_id
                mapping[v] = mapped
                next_id += 1
            v = mapped
        out |= v << shift
    return out


def _has_any_colored_plug(state: int, k: int, n_slots: int) -> bool:
    for i in range(n_slots):
        v = (state >> (i * 5)) & MASK5
        if 1 <= v <= k:
            return True
    return False


def count_solutions(
    size: int,
    pairs: Sequence[Tuple[int, int]],
    max_solutions: int = 2,
    state_cap: int = 0,
    find_two_witnesses: bool = False,
) -> Tuple[int, int, List[List[int]]]:
    """
    Exact Broken-Profile (Plug) DP solution counter for full-board Numberlink.

    Returns:
        (solution_count_capped, total_dp_states, witnesses)
        where each witness is a list of `size*size` cell edge bitmasks (bit0=down, bit1=right).
        If state_cap > 0 and a layer exceeds state_cap, returns (-1, total_dp_states, []).
    """
    k = len(pairs)
    n_slots = size + 1
    ep_grid = [0] * (size * size)
    for color_idx, (s_idx, e_idx) in enumerate(pairs):
        ep_grid[s_idx] = color_idx + 1
        ep_grid[e_idx] = color_idx + 1

    # Remaining endpoints strictly after each cell
    rem_eps = [0] * (size * size)
    rem = 2 * k
    for idx in range(size * size):
        if ep_grid[idx] != 0:
            rem -= 1
        rem_eps[idx] = rem

    dp: Dict[int, int] = {0: 1}
    total_states = 1

    # Optional parent tracking for witness reconstruction (up to 2 distinct parents per state)
    parents: Optional[List[Dict[int, List[Tuple[int, int]]]]] = (
        [] if find_two_witnesses else None
    )

    for r in range(size):
        can_down = r < size - 1
        for c in range(size):
            idx = r * size + c
            can_right = c < size - 1
            ep_col = ep_grid[idx]
            rem_after = rem_eps[idx]
            shift_c = c * 5
            shift_c1 = (c + 1) * 5
            clear_mask = ~((MASK5 << shift_c) | (MASK5 << shift_c1))
            is_row_end = c == size - 1

            next_dp: Dict[int, int] = {}
            layer_parents: Optional[Dict[int, List[Tuple[int, int]]]] = (
                {} if find_two_witnesses else None
            )

            def emit(prev_st: int, nxt_st: int, cnt: int, edge_mask: int) -> None:
                if rem_after == 0 and nxt_st != 0 and not _has_any_colored_plug(nxt_st, k, n_slots):
                    return
                if is_row_end:
                    nxt_st <<= 5
                cur = next_dp.get(nxt_st, 0)
                if cur < max_solutions:
                    nv = cur + cnt
                    next_dp[nxt_st] = max_solutions if nv > max_solutions else nv
                if layer_parents is not None:
                    plist = layer_parents.get(nxt_st)
                    if plist is None:
                        layer_parents[nxt_st] = [(prev_st, edge_mask)]
                    elif len(plist) < 2:
                        plist.append((prev_st, edge_mask))

            if ep_col != 0:
                # Endpoint cell: degree MUST be 1
                for st, cnt in dp.items():
                    left = (st >> shift_c) & MASK5
                    up = (st >> shift_c1) & MASK5
                    if left != 0 and up != 0:
                        continue
                    base = st & clear_mask
                    if left == 0 and up == 0:
                        if can_down:
                            emit(st, base | (ep_col << shift_c), cnt, 1)
                        if can_right:
                            emit(st, base | (ep_col << shift_c1), cnt, 2)
                    else:
                        p = left if left != 0 else up
                        if p == ep_col:
                            emit(st, base, cnt, 0)
                        elif p > k:
                            nxt = _replace_and_canonicalize(base, p, ep_col, k, n_slots)
                            emit(st, nxt, cnt, 0)
            else:
                # Non-endpoint cell: degree MUST be 2
                for st, cnt in dp.items():
                    left = (st >> shift_c) & MASK5
                    up = (st >> shift_c1) & MASK5
                    base = st & clear_mask
                    if left == 0 and up == 0:
                        if can_down and can_right:
                            raw = base | (31 << shift_c) | (31 << shift_c1)
                            nxt = _canonicalize(raw, k, n_slots)
                            emit(st, nxt, cnt, 3)
                    elif left == 0 or up == 0:
                        p = left if left != 0 else up
                        if can_down:
                            emit(st, base | (p << shift_c), cnt, 1)
                        if can_right:
                            emit(st, base | (p << shift_c1), cnt, 2)
                    else:
                        if left == up:
                            if left <= k:
                                emit(st, base, cnt, 0)
                            # else left == up > k: closed loop -> forbidden
                        elif left <= k and up <= k:
                            # Different colors meeting -> forbidden
                            continue
                        elif left <= k:
                            nxt = _replace_and_canonicalize(base, up, left, k, n_slots)
                            emit(st, nxt, cnt, 0)
                        elif up <= k:
                            nxt = _replace_and_canonicalize(base, left, up, k, n_slots)
                            emit(st, nxt, cnt, 0)
                        else:
                            nxt = _replace_and_canonicalize(base, up, left, k, n_slots)
                            emit(st, nxt, cnt, 0)

            dp = next_dp
            total_states += len(dp)
            if parents is not None and layer_parents is not None:
                parents.append(layer_parents)
            if not dp:
                return (0, total_states, [])
            if state_cap > 0 and len(dp) > state_cap:
                return (-1, total_states, [])

    sol_count = dp.get(0, 0)
    witnesses: List[List[int]] = []
    if find_two_witnesses and sol_count > 0 and parents is not None:
        # Backtrack up to 2 distinct witnesses from terminal state 0
        total_cells = size * size
        stack: List[Tuple[int, int, List[int]]] = [(total_cells - 1, 0, [])]
        while stack and len(witnesses) < min(2, sol_count):
            cell_i, st, rev_masks = stack.pop()
            if cell_i < 0:
                witnesses.append(list(reversed(rev_masks)))
                continue
            plist = parents[cell_i].get(st, ())
            for prev_st, emask in plist:
                stack.append((cell_i - 1, prev_st, rev_masks + [emask]))
    return (sol_count, total_states, witnesses)


def witness_to_color_grid(
    size: int, pairs: Sequence[Tuple[int, int]], edge_masks: Sequence[int]
) -> List[int]:
    """Convert cell edge bitmasks (bit0=down, bit1=right) into a flat color ID grid."""
    n2 = size * size
    adj: List[List[int]] = [[] for _ in range(n2)]
    for r in range(size):
        for c in range(size):
            idx = r * size + c
            m = edge_masks[idx]
            if m & 1:
                nxt = (r + 1) * size + c
                adj[idx].append(nxt)
                adj[nxt].append(idx)
            if m & 2:
                nxt = r * size + (c + 1)
                adj[idx].append(nxt)
                adj[nxt].append(idx)

    grid = [-1] * n2
    for color_id, (s_idx, e_idx) in enumerate(pairs):
        cur = s_idx
        prev = -1
        while True:
            grid[cur] = color_id
            if cur == e_idx:
                break
            nxts = [nb for nb in adj[cur] if nb != prev]
            if not nxts:
                break
            prev, cur = cur, nxts[0]
    return grid


def has_two_by_two_block(size: int, paths: Sequence[Sequence[int]]) -> bool:
    grid = [-1] * (size * size)
    for color_id, path in enumerate(paths):
        for cell in path:
            grid[cell] = color_id
    for r in range(size - 1):
        row0 = r * size
        row1 = row0 + size
        for c in range(size - 1):
            v = grid[row0 + c]
            if (
                v >= 0
                and grid[row0 + c + 1] == v
                and grid[row1 + c] == v
                and grid[row1 + c + 1] == v
            ):
                return True
    return False


def manhattan(a: int, b: int, size: int) -> int:
    return abs(a // size - b // size) + abs(a % size - b % size)


def would_create_2x2(grid: Sequence[int], r: int, c: int, color: int, size: int) -> bool:
    for dr in (-1, 0):
        r0 = r + dr
        if r0 < 0 or r0 + 1 >= size:
            continue
        for dc in (-1, 0):
            c0 = c + dc
            if c0 < 0 or c0 + 1 >= size:
                continue
            count = 0
            for rr in (r0, r0 + 1):
                for cc in (c0, c0 + 1):
                    if rr == r and cc == c:
                        count += 1
                    elif grid[rr * size + cc] == color:
                        count += 1
            if count == 4:
                return True
    return False


def generate_candidate_partition(
    size: int,
    min_pairs: int,
    max_pairs: int,
    rng: random.Random,
) -> Optional[List[List[int]]]:
    """
    Build a full-board path partition with:
      - Zero 2x2 same-color blocks
      - Every path length >= 3
      - Every pair's endpoints at Manhattan distance >= 2
      - Pair count in [min_pairs, max_pairs] (or slightly fewer, to allow uniqueness splitting)
    """
    n2 = size * size
    grid = [-1] * n2
    paths: List[List[int]] = []
    # Aim slightly lower on larger boards so uniqueness-tightening split has headroom
    target_pairs = rng.randint(min_pairs, max(min_pairs, max_pairs - (1 if size >= 8 else 0)))

    def empty_neighbors(cell: int) -> List[int]:
        r, c = divmod(cell, size)
        res = []
        for dr, dc in DIRS:
            nr, nc = r + dr, c + dc
            if 0 <= nr < size and 0 <= nc < size:
                ni = nr * size + nc
                if grid[ni] == -1:
                    res.append(ni)
        return res

    empty_count = n2
    color_id = 0

    while empty_count > 0:
        if color_id > max_pairs + 4:
            return None

        # Choose most constrained empty cell (Warnsdorff heuristic)
        best_deg = 5
        best_cells: List[int] = []
        for cell in range(n2):
            if grid[cell] == -1:
                deg = len(empty_neighbors(cell))
                if deg < best_deg:
                    best_deg = deg
                    best_cells = [cell]
                elif deg == best_deg:
                    best_cells.append(cell)

        if not best_cells:
            break
        start = rng.choice(best_cells)
        if best_deg == 0:
            # Isolated single cell -> try absorbing into an adjacent path endpoint
            absorbed = False
            r, c = divmod(start, size)
            nbs = []
            for dr, dc in DIRS:
                nr, nc = r + dr, c + dc
                if 0 <= nr < size and 0 <= nc < size:
                    nbs.append(nr * size + nc)
            rng.shuffle(nbs)
            for nb in nbs:
                cid = grid[nb]
                if cid < 0:
                    continue
                p = paths[cid]
                if p[-1] == nb and manhattan(p[0], start, size) >= 2 and not would_create_2x2(grid, r, c, cid, size):
                    p.append(start)
                    grid[start] = cid
                    empty_count -= 1
                    absorbed = True
                    break
                if p[0] == nb and manhattan(p[-1], start, size) >= 2 and not would_create_2x2(grid, r, c, cid, size):
                    p.insert(0, start)
                    grid[start] = cid
                    empty_count -= 1
                    absorbed = True
                    break
            if not absorbed:
                return None
            continue

        remaining_pairs = max(1, target_pairs - len(paths))
        avg_len = empty_count / remaining_pairs
        desired_len = max(3, int(round(avg_len * rng.uniform(0.65, 1.45))))
        desired_len = min(desired_len, empty_count)

        path = [start]
        grid[start] = color_id
        empty_count -= 1

        while len(path) < desired_len and empty_count > 0:
            cur = path[-1]
            cands = []
            for ni in empty_neighbors(cur):
                nr, nc = divmod(ni, size)
                if would_create_2x2(grid, nr, nc, color_id, size):
                    continue
                cands.append(ni)
            if not cands:
                break

            # Score candidates: prefer Warnsdorff (low remaining degree) + turning variety
            prev = path[-2] if len(path) >= 2 else -1
            prev_dr = (cur // size - prev // size) if prev >= 0 else 0
            prev_dc = (cur % size - prev % size) if prev >= 0 else 0

            scored: List[Tuple[float, int]] = []
            for ni in cands:
                deg = len(empty_neighbors(ni))
                # Check if skipping a degree-1 neighbor of cur would strand it
                nr, nc = divmod(ni, size)
                dr = nr - cur // size
                dc = nc - cur % size
                is_turn = prev >= 0 and (dr != prev_dr or dc != prev_dc)
                # Prefer lower degree (Warnsdorff) and mild preference for turns
                score = deg * 2.0 - (0.65 if is_turn else 0.0) + rng.uniform(0.0, 1.35)
                if deg == 1:
                    score -= 1.5
                scored.append((score, ni))

            scored.sort(key=lambda x: x[0])
            nxt = scored[0][1]
            path.append(nxt)
            grid[nxt] = color_id
            empty_count -= 1

            # If we reached desired_len, keep extending if currently adjacent to start
            if len(path) >= desired_len and manhattan(path[0], path[-1], size) < 2:
                desired_len += 1

        # If path is too short or endpoints adjacent, try extending or merging
        while (len(path) < 3 or manhattan(path[0], path[-1], size) < 2) and empty_count > 0:
            cur = path[-1]
            cands = [
                ni
                for ni in empty_neighbors(cur)
                if not would_create_2x2(grid, ni // size, ni % size, color_id, size)
            ]
            if not cands:
                break
            nxt = rng.choice(cands)
            path.append(nxt)
            grid[nxt] = color_id
            empty_count -= 1

        paths.append(path)
        color_id += 1

    # Merge any short paths (< 3) or adjacent-endpoint paths into neighboring path endpoints
    changed = True
    while changed:
        changed = False
        bad_idx = -1
        for i, p in enumerate(paths):
            if len(p) < 3 or manhattan(p[0], p[-1], size) < 2:
                bad_idx = i
                break
        if bad_idx == -1 and len(paths) > max_pairs:
            # Merge shortest path with an adjacent endpoint if possible
            bad_idx = min(range(len(paths)), key=lambda i: len(paths[i]))
        if bad_idx == -1:
            break

        p = paths[bad_idx]
        merged = False
        # Try attaching p (or reversed p) to another path's endpoint
        for end_a in (p[0], p[-1]):
            r, c = divmod(end_a, size)
            for dr, dc in DIRS:
                nr, nc = r + dr, c + dc
                if 0 <= nr < size and 0 <= nc < size:
                    nb = nr * size + nc
                    other_idx = grid[nb]
                    if other_idx == bad_idx or other_idx < 0:
                        continue
                    q = paths[other_idx]
                    if q[0] != nb and q[-1] != nb:
                        continue
                    # Orient p and q so end_a meets nb
                    p_seq = p if end_a == p[0] else list(reversed(p))
                    q_seq = q if nb == q[-1] else list(reversed(q))
                    combined = q_seq + p_seq
                    if manhattan(combined[0], combined[-1], size) < 2:
                        continue
                    # Temporarily check 2x2 block
                    ok = True
                    for cell in p_seq:
                        if would_create_2x2(grid, cell // size, cell % size, other_idx, size):
                            ok = False
                            break
                    if not ok:
                        continue
                    # Commit merge (also recheck full combined for safety)
                    old_cells = list(p_seq)
                    for cell in old_cells:
                        grid[cell] = other_idx
                    if has_two_by_two_block(size, [combined]):
                        for cell in old_cells:
                            grid[cell] = bad_idx
                        continue
                    paths[other_idx] = combined
                    paths.pop(bad_idx)
                    # Re-index grid
                    for new_cid, path_cells in enumerate(paths):
                        for cell in path_cells:
                            grid[cell] = new_cid
                    merged = True
                    changed = True
                    break
            if merged:
                break
        if not merged:
            return None

    # Validate final partition
    if not (min_pairs <= len(paths) <= max_pairs):
        return None
    for p in paths:
        if len(p) < 3 or manhattan(p[0], p[-1], size) < 2:
            return None
    if has_two_by_two_block(size, paths):
        return None
    return paths


def try_tighten_to_unique(
    size: int,
    paths: List[List[int]],
    min_pairs: int,
    max_pairs: int,
    rng: random.Random,
    state_cap: int = 35000,
) -> Optional[Tuple[List[List[int]], int]]:
    """
    Check uniqueness via Broken-Profile DP. If multiple solutions exist and pair count < max_pairs,
    split a path that differs between two witness solutions to eliminate alternate routings!
    """
    cur_paths = [list(p) for p in paths]

    for _ in range(4):
        pairs = [(p[0], p[-1]) for p in cur_paths]
        sol_count, dp_states, witnesses = count_solutions(
            size,
            pairs,
            max_solutions=2,
            state_cap=state_cap,
            find_two_witnesses=(len(cur_paths) < max_pairs),
        )
        if sol_count == 1:
            if len(cur_paths) < min_pairs:
                # Split the longest path once to reach min_pairs
                if len(cur_paths) < max_pairs:
                    longest_i = max(range(len(cur_paths)), key=lambda i: len(cur_paths[i]))
                    lp = cur_paths[longest_i]
                    split_opts = [
                        k
                        for k in range(3, len(lp) - 2)
                        if manhattan(lp[0], lp[k - 1], size) >= 2
                        and manhattan(lp[k], lp[-1], size) >= 2
                    ]
                    if split_opts:
                        k = rng.choice(split_opts)
                        cur_paths[longest_i] = lp[:k]
                        cur_paths.append(lp[k:])
                        continue
                return None
            return (cur_paths, dp_states)

        if sol_count != 2 or len(cur_paths) >= max_pairs or len(witnesses) < 2:
            return None

        # Find cells where the two witness solutions assign different colors
        g0 = witness_to_color_grid(size, pairs, witnesses[0])
        g1 = witness_to_color_grid(size, pairs, witnesses[1])
        diff_cells = {i for i in range(size * size) if g0[i] != g1[i]}
        if not diff_cells:
            return None

        # Try splitting a path that contains a differing cell into two valid subpaths
        cand_splits: List[Tuple[int, int]] = []
        for pi, p in enumerate(cur_paths):
            if len(p) < 6:
                continue
            for split_k in range(3, len(p) - 2):
                if p[split_k - 1] in diff_cells or p[split_k] in diff_cells:
                    if (
                        manhattan(p[0], p[split_k - 1], size) >= 2
                        and manhattan(p[split_k], p[-1], size) >= 2
                    ):
                        cand_splits.append((pi, split_k))
        if not cand_splits:
            return None

        pi, split_k = rng.choice(cand_splits)
        p = cur_paths[pi]
        cur_paths[pi] = p[:split_k]
        cur_paths.append(p[split_k:])

    return None


def compute_difficulty(size: int, paths: Sequence[Sequence[int]], dp_states: int) -> int:
    """Compute an intuitive difficulty score combining turns, detours, interior endpoints, and DP states."""
    total_bends = 0
    detour_score = 0.0
    interior_endpoints = 0

    for p in paths:
        for i in range(1, len(p) - 1):
            r0, c0 = divmod(p[i - 1], size)
            r1, c1 = divmod(p[i], size)
            r2, c2 = divmod(p[i + 1], size)
            if (r1 - r0) != (r2 - r1) or (c1 - c0) != (c2 - c1):
                total_bends += 1
        md = manhattan(p[0], p[-1], size)
        detour_score += max(0.0, (len(p) - 1) - md)
        for ep in (p[0], p[-1]):
            r, c = divmod(ep, size)
            if 0 < r < size - 1 and 0 < c < size - 1:
                interior_endpoints += 1

    state_term = int(math.log2(max(1, dp_states)) * 2.0)
    return int(round(total_bends * 2.0 + detour_score * 1.5 + interior_endpoints * 2.5 + state_term))


def canonical_puzzle_signature(size: int, paths: Sequence[Sequence[int]]) -> Tuple[int, Tuple[Tuple[int, int], ...]]:
    """Color-permutation-invariant signature of a puzzle's endpoint pairs."""
    ep_pairs = tuple(sorted((min(p[0], p[-1]), max(p[0], p[-1])) for p in paths))
    return (size, ep_pairs)


def canonicalize_color_order(paths: List[List[int]]) -> List[List[int]]:
    """Order colors deterministically by minimum endpoint cell index."""
    normalized = []
    for p in paths:
        if p[0] <= p[-1]:
            normalized.append(list(p))
        else:
            normalized.append(list(reversed(p)))
    normalized.sort(key=lambda p: (p[0], p[-1]))
    return normalized


def verify_puzzle_strict(size: int, paths: Sequence[Sequence[int]], min_pairs: int, max_pairs: int) -> None:
    """Independent strict verification of all puzzle invariants."""
    assert min_pairs <= len(paths) <= max_pairs <= 12, f"Bad pair count {len(paths)}"
    seen: Set[int] = set()
    for p in paths:
        assert len(p) >= 3, f"Short path len={len(p)}"
        assert manhattan(p[0], p[-1], size) >= 2, "Adjacent endpoints"
        for i, cell in enumerate(p):
            assert 0 <= cell < size * size, f"Out of bounds {cell}"
            assert cell not in seen, f"Duplicate cell {cell}"
            seen.add(cell)
            if i > 0:
                assert manhattan(p[i - 1], cell, size) == 1, "Non-adjacent path step"
    assert len(seen) == size * size, f"Incomplete coverage {len(seen)}/{size*size}"
    assert not has_two_by_two_block(size, paths), "Contains 2x2 same-color block"
    pairs = [(p[0], p[-1]) for p in paths]
    sol_count, _, _ = count_solutions(size, pairs, max_solutions=2, state_cap=0, find_two_witnesses=False)
    assert sol_count == 1, f"Non-unique solution count={sol_count}"


def generate_batch(
    size: int,
    count: int,
    min_pairs: int,
    max_pairs: int,
    rng: random.Random,
    used_signatures: Set[Tuple[int, Tuple[Tuple[int, int], ...]]],
    label: str,
) -> List[Tuple[int, List[List[int]]]]:
    """Generate `count` unique, verified puzzles of the given size."""
    results: List[Tuple[int, List[List[int]]]] = []
    attempts = 0
    t0 = time.perf_counter()
    # Allow slightly higher state cap on 10x10 while skipping pathological huge-branching boards
    state_cap = 15000 if size <= 8 else (28000 if size == 9 else 45000)

    while len(results) < count:
        attempts += 1
        cand = generate_candidate_partition(size, min_pairs, max_pairs, rng)
        if cand is None:
            continue
        tightened = try_tighten_to_unique(size, cand, min_pairs, max_pairs, rng, state_cap=state_cap)
        if tightened is None:
            continue
        final_paths, dp_states = tightened
        final_paths = canonicalize_color_order(final_paths)
        sig = canonical_puzzle_signature(size, final_paths)
        if sig in used_signatures:
            continue

        # Double-check all invariants (including exact uncapped verification if needed)
        if has_two_by_two_block(size, final_paths):
            continue
        if any(len(p) < 3 or manhattan(p[0], p[-1], size) < 2 for p in final_paths):
            continue
        if not (min_pairs <= len(final_paths) <= max_pairs):
            continue

        used_signatures.add(sig)
        diff = compute_difficulty(size, final_paths, dp_states)
        results.append((diff, final_paths))

    dt = time.perf_counter() - t0
    diffs = [d for d, _ in results]
    pair_counts = [len(p) for _, p in results]
    print(
        f"  [{label}] {size}x{size}: {len(results)} levels in {dt:.2f}s "
        f"({attempts} attempts, pairs {min(pair_counts)}..{max(pair_counts)}, "
        f"difficulty {min(diffs)}..{max(diffs)})",
        flush=True,
    )
    return results


def main() -> int:
    t_start = time.perf_counter()
    rng = random.Random(SEED)
    used_signatures: Set[Tuple[int, Tuple[Tuple[int, int], ...]]] = set()

    repo_root = Path(__file__).resolve().parents[2]
    out_dir = repo_root / "shared" / "src" / "commonMain" / "composeResources" / "files"
    out_dir.mkdir(parents=True, exist_ok=True)

    print("Generating 300 pack levels (5x5..10x10)...", flush=True)
    packs_payload = []
    all_pack_verify: List[Tuple[int, List[List[int]], int, int]] = []

    for pack_id, size, level_count, min_pairs, max_pairs in PACK_SPECS:
        batch = generate_batch(size, level_count, min_pairs, max_pairs, rng, used_signatures, pack_id)
        batch.sort(key=lambda item: item[0])
        levels_json = []
        for idx, (diff, paths) in enumerate(batch):
            level_id = f"{pack_id}_{idx + 1:02d}"
            levels_json.append({
                "id": level_id,
                "n": size,
                "d": diff,
                "s": paths,
            })
            all_pack_verify.append((size, paths, min_pairs, max_pairs))
        packs_payload.append({
            "id": pack_id,
            "nameKey": pack_id,
            "gridSize": size,
            "levels": levels_json,
        })

    print("Generating 365 daily pool levels (6x6..9x9)...", flush=True)
    daily_raw: List[Tuple[int, int, List[List[int]], int, int]] = []
    for size, count, min_pairs, max_pairs in DAILY_SPECS:
        batch = generate_batch(size, count, min_pairs, max_pairs, rng, used_signatures, f"daily_{size}x{size}")
        for diff, paths in batch:
            daily_raw.append((size, diff, paths, min_pairs, max_pairs))

    # Deterministically shuffle daily pool so consecutive days vary in grid size & difficulty
    rng.shuffle(daily_raw)
    daily_levels_json = []
    for idx, (size, diff, paths, _, _) in enumerate(daily_raw):
        daily_levels_json.append({
            "id": f"daily_{idx + 1:03d}",
            "n": size,
            "d": diff,
            "s": paths,
        })

    print("Running full strict verification pass on all 665 puzzles...", flush=True)
    t_ver = time.perf_counter()
    for size, paths, min_p, max_p in all_pack_verify:
        verify_puzzle_strict(size, paths, min_p, max_p)
    for size, _, paths, min_p, max_p in daily_raw:
        verify_puzzle_strict(size, paths, min_p, max_p)
    assert len(used_signatures) == 300 + 365, f"Duplicate detected! Unique={len(used_signatures)}"
    ver_dt = time.perf_counter() - t_ver
    print(f"Verified all 665 puzzles (100% unique, zero 2x2, zero adjacent endpoints) in {ver_dt:.2f}s!", flush=True)

    packs_path = out_dir / "packs.json"
    daily_path = out_dir / "daily_pool.json"

    packs_doc = {"version": 1, "packs": packs_payload}
    daily_doc = {"version": 1, "levels": daily_levels_json}

    packs_path.write_text(json.dumps(packs_doc, separators=(",", ":")), encoding="utf-8")
    daily_path.write_text(json.dumps(daily_doc, separators=(",", ":")), encoding="utf-8")

    total_dt = time.perf_counter() - t_start
    print(
        f"Done in {total_dt:.2f}s!\n"
        f"  Wrote {packs_path} ({packs_path.stat().st_size:,} bytes)\n"
        f"  Wrote {daily_path} ({daily_path.stat().st_size:,} bytes)",
        flush=True,
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
