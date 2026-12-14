import { useMutation } from '@apollo/client';
import { useState, type FormEvent } from 'react';
import { RunCustomerHelpDocument } from '../../graphql/decisions';
import { describeError } from '../applications/errors';
import { Alert, Button } from '../ui';

/** The customer help agent behind "Ask a question". Advisory text only. */
export function AskQuestionForm({ applicationId }: { applicationId: string }) {
  const [run, state] = useMutation(RunCustomerHelpDocument);
  const [question, setQuestion] = useState('');
  const [error, setError] = useState<string>();

  async function submit(e: FormEvent) {
    e.preventDefault();
    setError(undefined);
    try {
      await run({ variables: { input: { applicationId, agentType: 'CUSTOMER_HELP', question } } });
    } catch (err) {
      setError(describeError(err).message);
    }
  }

  const answer = state.data?.runAdvisoryAgent.run.outputText;
  return (
    <form onSubmit={(e) => void submit(e)} aria-label="Ask a question" className="mt-4">
      <label htmlFor="help-question">Your question</label>
      <textarea id="help-question" className="input min-h-[110px]" value={question} onChange={(e) => setQuestion(e.target.value)} maxLength={500} />
      <div className="mt-3">
        <Button type="submit" variant="secondary" disabled={state.loading || question.trim() === ''}>
          Send question
        </Button>
      </div>
      {error && (
        <p className="error-text" role="alert">
          {error}
        </p>
      )}
      {answer && (
        <div className="mt-4">
          <Alert tone="info">
            <p>{answer}</p>
          </Alert>
        </div>
      )}
    </form>
  );
}
