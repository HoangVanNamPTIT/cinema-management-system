export function parseApiJson(text: string): unknown {
  return JSON.parse(text, (_key: string, value: unknown, context?: { source?: string }) => {
    if (typeof value !== 'number' || !Number.isInteger(value) || Number.isSafeInteger(value)) {
      return value;
    }
    const source = context?.source;
    if (!source || !/^-?\d+$/.test(source)) {
      throw new Error('Cannot decode an integer without its exact JSON representation.');
    }
    return BigInt(source);
  });
}
