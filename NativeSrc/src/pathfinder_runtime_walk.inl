#pragma once

namespace v5pf::detail {

inline Int3 Runtime::walkStart(const Int3& start) {
  int y = start.y;
  // Rounding the player's feet while bobbing can put the start just above the surface.
  if (!hasFlag(flagsAt(start.x, y, start.z), VF_SWIMMABLE_WATER)) {
    if (!hasFlag(flagsAt(start.x, y - 1, start.z), VF_SWIMMABLE_WATER)) return start;
    --y;
  }
  while (hasFlag(flagsAt(start.x, y + 1, start.z), VF_SWIMMABLE_WATER)) ++y;
  return isSafe(start.x, y, start.z) ? Int3{start.x, y, start.z} : start;
}

inline bool Runtime::moveTraverse(const Int3& current, const int dx, const int dz, MoveOut& out) {
  const int destX = current.x + dx;
  const int destZ = current.z + dz;
  if (!isSafe(destX, current.y, destZ)) return false;

  out.pos = {destX, current.y, destZ};
  out.cost = ActionCosts::SPRINT_ONE_BLOCK_TIME +
    pathPenalty(destX, current.y, destZ);
  return true;
}

inline bool Runtime::moveDiagonal(const Int3& current, const int dx, const int dz, MoveOut& out) {
  const int destX = current.x + dx;
  const int destZ = current.z + dz;

  if (!isPassable(destX, current.y, current.z)) return false;
  if (!isPassable(current.x, current.y, destZ)) return false;
  if (!isPassable(destX, current.y + 1, current.z)) return false;
  if (!isPassable(current.x, current.y + 1, destZ)) return false;
  if (!isSafe(destX, current.y, destZ)) return false;
  const bool swimming = hasFlag(flagsAt(current.x, current.y, current.z) | flagsAt(destX, current.y, destZ), VF_SWIMMABLE_WATER);
  if (swimming && (!isPassable(destX, current.y + 2, current.z) || !isPassable(current.x, current.y + 2, destZ))) return false;

  out.pos = {destX, current.y, destZ};
  out.cost = ActionCosts::SPRINT_DIAGONAL_TIME +
    pathPenalty(destX, current.y, destZ);
  return true;
}

inline bool Runtime::moveAscend(const Int3& current, const int dx, const int dz, MoveOut& out) {
  const int destX = current.x + dx;
  const int destZ = current.z + dz;

  if (!isPassableFlags(flagsAt(current.x, current.y + 2, current.z))) return false;

  int destY = current.y + 1;
  uint16_t destSupport = flagsAt(destX, current.y, destZ);
  if (!hasFlag(destSupport, VF_SOLID | VF_SWIMMABLE_WATER) || hasFlag(destSupport, VF_FENCE_LIKE)) return false;
  const bool swimming = hasFlag(flagsAt(current.x, current.y, current.z), VF_SWIMMABLE_WATER);
  // A swimmer can crest a half step above the waterline, but not a full block.
  if (swimming) {
    const uint16_t lip = flagsAt(destX, destY, destZ);
    if (hasFlag(lip, VF_SLAB_BOTTOM | VF_STAIRS_BOTTOM)) {
      if (!isPassable(current.x, current.y + 3, current.z)) return false;
      destSupport = lip;
      ++destY;
    }
  }
  if (!isSafe(destX, destY, destZ)) return false;

  const uint16_t srcSupport = flagsAt(current.x, current.y - 1, current.z);
  const bool srcBottom = hasFlag(srcSupport, VF_SLAB_BOTTOM);
  const bool destBottom = hasFlag(destSupport, VF_SLAB_BOTTOM);

  if (!swimming && srcBottom && !destBottom) return false;

  const bool srcStair = hasFlag(srcSupport, VF_STAIRS_BOTTOM);
  const bool destStair = hasFlag(destSupport, VF_STAIRS_BOTTOM);

  out.pos = {destX, destY, destZ};
  float baseCost = ActionCosts::JUMP_UP_ONE_BLOCK_TIME;
  if (destBottom || srcStair || destStair) {
    baseCost = ActionCosts::SLAB_ASCENT_TIME;
  }

  out.cost = baseCost +
    pathPenalty(destX, destY, destZ);
  return true;
}

inline bool Runtime::moveDescend(const Int3& current, const int dx, const int dz, MoveOut& out) {
  const int destX = current.x + dx;
  const int destZ = current.z + dz;

  if (!isPassable(destX, current.y + 1, destZ)) return false;
  const uint16_t entry = flagsAt(destX, current.y, destZ);
  if (!isPassableFlags(entry) || hasFlag(entry, VF_SWIMMABLE_WATER)) return false;
  if (!isPassable(destX, current.y - 1, destZ)) return false;

  constexpr int maxFallHeight = 20;

  for (int dropBlocks = 1; dropBlocks <= maxFallHeight; dropBlocks++) {
    const int destY = current.y - dropBlocks;
    const uint16_t floorFlags = flagsAt(destX, destY - 1, destZ);
    if (isPassableFlags(floorFlags) && !hasFlag(flagsAt(destX, destY, destZ), VF_SWIMMABLE_WATER)) continue;
    if (!isSafe(destX, destY, destZ)) return false;

    float totalCost = ActionCosts::WALK_OFF_EDGE_TIME + ActionCosts::getFallTime(dropBlocks);
    if (dropBlocks > 3) {
      const int excess = dropBlocks - 3;
      totalCost += static_cast<float>(excess * excess) * 2.0f;
    }

    totalCost += pathPenalty(destX, destY, destZ);

    out.pos = {destX, destY, destZ};
    out.cost = totalCost;
    return true;
  }

  return false;
}

} // namespace v5pf::detail
