package com.xenowarriors.gov;

/**
 * The reclining healing pod (Rhalix's, in the Season 2 manga): the same pod - get in, heal, the glass opens - but the
 * capsule leans back on its plinth and whoever's inside lies back in it (drawn leaning: client.gov.ReclinePodLean).
 */
public class ReclinePodBlock extends HealingPodBlock {
    /** How far the capsule (and whoever's in it) leans back, degrees. */
    public static final float LEAN = 45F;

    public ReclinePodBlock(Properties p) { super(p); }
}
