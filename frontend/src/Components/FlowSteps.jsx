import { Fragment } from 'react';

const STEPS = [
  { tag: '01', name: 'Course' },
  { tag: '02', name: 'Payment' },
  { tag: '03', name: 'Access' },
];

// stage: 'pay' | 'success' | 'failed'
const STATES = {
  pay: ['done', 'active', ''],
  success: ['done', 'done', 'done'],
  failed: ['done', 'failed', ''],
};

// Curved connector: goes down to the middle node, then back up
const PATHS = ['M0 23 C 28 23, 28 45, 56 45', 'M0 45 C 28 45, 28 23, 56 23'];

export default function FlowSteps({ stage = 'pay' }) {
  const states = STATES[stage] || STATES.pay;

  return (
    <div className="flow" role="img" aria-label="Checkout progress">
      {STEPS.map((step, index) => (
        <Fragment key={step.tag}>
          <div
            className={[
              'flow-node', states[index],
              index === 0 ? 'is-first' : '',
              index === 1 ? 'down' : '',
              index === STEPS.length - 1 ? 'is-last' : '',
            ].join(' ')}
          >
            <span className="mono-label">{step.tag}</span>
            <strong>{step.name}</strong>
          </div>

          {index < STEPS.length - 1 && (
            <svg
              className={states[index] === 'done' && states[index + 1] ? 'flow-link on' : 'flow-link'}
              viewBox="0 0 56 68" aria-hidden="true"
            >
              <path d={PATHS[index]} />
            </svg>
          )}
        </Fragment>
      ))}
    </div>
  );
}