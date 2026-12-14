import { useMutation, useQuery } from '@apollo/client';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { describeError } from '../applications/errors';
import { useIdempotencyKey } from '../applications/useIdempotencyKey';
import { StartApplicationDocument } from '../../graphql/applications';
import { DecisionsDocument } from '../../graphql/decisions';
import { BasicAccountOfferCard } from './BasicAccountOfferCard';
import { DeclinedCard } from './DeclinedCard';
import { ApprovedCard, ManualReviewCard } from './ManualReviewCard';

interface Props {
  applicationId: string;
  state: string;
  replyBy: string | null;
  productName: string;
  onRefresh: () => void;
}

/** Chooses the decision card for the lifecycle state. In-progress states are handled by StatusPage itself. */
export function DecisionPanel({ applicationId, state, replyBy, productName, onRefresh }: Props) {
  const navigate = useNavigate();
  const declined = state === 'DECLINED';
  const decisions = useQuery(DecisionsDocument, { variables: { applicationId }, skip: !declined });
  const [start, startState] = useMutation(StartApplicationDocument);
  const { keyFor, rotate } = useIdempotencyKey();
  const [dismissed, setDismissed] = useState(false);
  const [error, setError] = useState<string>();

  if (state === 'MANUAL_REVIEW') return <ManualReviewCard replyBy={replyBy} onRefresh={onRefresh} />;
  if (state === 'APPROVED') return <ApprovedCard applicationId={applicationId} />;
  if (!declined) return null;

  const decision = decisions.data?.decisions.items.find((d) => d.outcome === 'DECLINED');
  const reasons = [...(decision?.declineReasons ?? [])].sort((a, b) => a.displayOrder - b.displayOrder);
  const offer = decision?.basicAccountOffer;

  async function choose(productId: string) {
    setError(undefined);
    try {
      const result = await start({ variables: { input: { productId, idempotencyKey: keyFor(productId) } } });
      rotate();
      const created = result.data?.startApplication.application;
      if (created) void navigate(`/apply/${created.id}/details`);
    } catch (e) {
      setError(describeError(e).message);
    }
  }

  return (
    <DeclinedCard productName={productName} reasons={reasons}>
      {offer && offer.offerStatus === 'OFFERED' && !dismissed && (
        <BasicAccountOfferCard busy={startState.loading} error={error} onChoose={() => void choose(offer.basicProductId)} onDecline={() => setDismissed(true)} />
      )}
    </DeclinedCard>
  );
}
