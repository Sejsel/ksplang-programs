use std::collections::{BinaryHeap, HashMap};
use common::input_utils::count_chars;
use common::raw_i64::RawI64;
use common::raw_input::parse_u32_unchecked;
use common::input_size;
use common::instructions::bitshift;

struct HeapEntry {
    distance: u32,
    from: u32,
    to: u32,
}

impl Ord for HeapEntry {
    fn cmp(&self, other: &Self) -> std::cmp::Ordering {
        other.distance.cmp(&self.distance).reverse()
    }
}

impl PartialOrd for HeapEntry {
    fn partial_cmp(&self, other: &Self) -> Option<std::cmp::Ordering> {
        Some(self.cmp(other))
    }
}

impl PartialEq for HeapEntry {
    fn eq(&self, other: &Self) -> bool {
        self.distance == other.distance
    }
}

impl Eq for HeapEntry {}

const CONNECTION_COUNT: usize = 1000;
const BIGGEST_GROUP_COUNT: usize = 3;

#[unsafe(no_mangle)]
pub extern "C" fn solve() -> RawI64 {
    let input_size = input_size();

    let rows = count_chars(0, input_size, '\n');
    let mut input_pos = 0;

    let mut positions: Vec<(u16, u16, u16)> = Vec::with_capacity(rows as usize);
    let mut distance_heap: BinaryHeap<HeapEntry> = BinaryHeap::new();

    for _ in 0..rows {
        let x = unsafe { parse_u32_unchecked(&mut input_pos, ',') };
        let y = unsafe { parse_u32_unchecked(&mut input_pos, ',') };
        let z = unsafe { parse_u32_unchecked(&mut input_pos, '\n') };
        positions.push((x as u16, y as u16, z as u16));
    }

    for i in 0..rows {
        for j in i..rows {
            let (x1, y1, z1) = positions[i as usize];
            let (x2, y2, z2) = positions[j as usize];
            let dx = (x1 as i32 - x2 as i32).abs() as u32;
            let dy = (y1 as i32 - y2 as i32).abs() as u32;
            let dz = (z1 as i32 - z2 as i32).abs() as u32;
            let distance = dx*dx + dy*dy + dz*dz;
            distance_heap.push(HeapEntry { distance, from: i, to: j });
        }
    }

    let mut neighbors: Vec<Vec<u32>> = vec![Vec::new(); rows as usize];

    for pair in distance_heap.iter().take(CONNECTION_COUNT) {
        neighbors[pair.from as usize].push(pair.to);
        neighbors[pair.to as usize].push(pair.from);
    }

    let mut mappings: Vec<u32> = vec![0; rows as usize];
    let mut group_sizes: Vec<u32> = Vec::new();
    let mut next_group_id = 1;

    for i in 0..rows as usize {
        if mappings[i] != 0 {
            continue;
        }

        let group_id = next_group_id;
        next_group_id += 1;
        let mut group_size = 0;

        let mut stack: Vec<usize> = Vec::new();
        stack.push(i);

        while let Some(current) = stack.pop() {
            if mappings[current] != 0 {
                continue;
            }
            mappings[current] = group_id;
            group_size += 1;

            for &neighbor in &neighbors[current] {
                if mappings[neighbor as usize] == 0 {
                    stack.push(neighbor as usize);
                }
            }
        }

        group_sizes.push(group_size);
    }

    // Multiply largest 3 group sizes
    group_sizes.sort_unstable_by(|a, b| b.cmp(a));
    let mut result: RawI64 = 1.into();
    for &size in group_sizes.iter().take(BIGGEST_GROUP_COUNT) {
        result *= (size as i64).into()
    }

    result
}
